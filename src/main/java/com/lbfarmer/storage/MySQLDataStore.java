package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.config.MainConfig;
import com.lbfarmer.farmer.Farmer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * MySQL-backed {@link DataStore}. Farmers are persisted as {@link FarmerCodec}
 * YAML blobs in a single {@code LONGTEXT} column, keeping the format identical
 * to the file-backed store. Uses a small lazy connection pool; the MySQL JDBC
 * driver is shaded into the jar.
 */
public final class MySQLDataStore implements DataStore {
    private static final String DRIVER="com.mysql.cj.jdbc.Driver";
    private static final int POOL_SIZE=5;

    private final String url,user,password; private final FarmerCodec codec;
    private final Queue<Connection> pool=new ConcurrentLinkedQueue<>();
    private boolean initialized;

    public MySQLDataStore(LevelsConfig levels,MainConfig config){
        this.codec=new FarmerCodec(levels);
        this.url="jdbc:mysql://"+config.mysqlHost()+":"+config.mysqlPort()+"/"+config.mysqlDatabase()+"?useSSL=false&serverTimezone=UTC&characterEncoding=utf8";
        this.user=config.mysqlUser(); this.password=config.mysqlPassword();
    }

    @Override public void init(){
        if(initialized)return;
        try{SqliteDataStore.loadDriver("com.lbfarmer.libs.mysql.cj.jdbc.Driver",DRIVER);}catch(ClassNotFoundException e){
            throw new IllegalStateException("MySQL JDBC driver not found inside the jar. Set storage-type: yaml or sqlite.",e);
        }
        try(Connection c=open();Statement s=c.createStatement()){
            s.executeUpdate("CREATE TABLE IF NOT EXISTS lbfarmers (id VARCHAR(36) PRIMARY KEY, data LONGTEXT NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        }catch(SQLException e){
            throw new IllegalStateException("Cannot initialize MySQL storage: "+e.getMessage(),e);
        }
        initialized=true;
    }

    @Override public Farmer load(UUID id){
        Connection c=null;
        try{
            c=open();
            try(PreparedStatement ps=c.prepareStatement("SELECT data FROM lbfarmers WHERE id=?")){
                ps.setString(1,id.toString());
                try(ResultSet rs=ps.executeQuery()){
                    return rs.next()?codec.deserialize(rs.getString("data")):null;
                }
            }
        }catch(SQLException e){
            throw new IllegalStateException("Failed loading farmer "+id,e);
        }finally{release(c);}
    }

    @Override public Collection<Farmer> loadAll(){
        Connection c=null;
        List<Farmer> result=new ArrayList<>();
        try{
            c=open();
            try(Statement s=c.createStatement();ResultSet rs=s.executeQuery("SELECT id,data FROM lbfarmers")){
                while(rs.next()){
                    try{result.add(codec.deserialize(rs.getString("data")));}
                    catch(Exception corrupt){ /* skip corrupt row */ }
                }
            }
        }catch(SQLException e){
            throw new IllegalStateException("Failed loading farmers",e);
        }finally{release(c);}
        return List.copyOf(result);
    }

    @Override public void save(Farmer f){
        Connection c=null;
        try{
            c=open();
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO lbfarmers (id,data) VALUES (?,?) ON DUPLICATE KEY UPDATE data=VALUES(data)")){
                ps.setString(1,f.getId().toString());
                ps.setString(2,codec.serialize(f));
                ps.executeUpdate();
            }
        }catch(SQLException e){
            throw new IllegalStateException("Failed saving farmer "+f.getId(),e);
        }finally{release(c);}
    }

    @Override public void delete(UUID id){
        Connection c=null;
        try{
            c=open();
            try(PreparedStatement ps=c.prepareStatement("DELETE FROM lbfarmers WHERE id=?")){
                ps.setString(1,id.toString());
                ps.executeUpdate();
            }
        }catch(SQLException e){
            throw new IllegalStateException("Failed deleting farmer "+id,e);
        }finally{release(c);}
    }

    @Override public void close(){
        Connection c;
        while((c=pool.poll())!=null){
            try{c.close();}catch(SQLException ignored){}
        }
    }

    private Connection open() throws SQLException {
        Connection c=pool.poll();
        if(c!=null&&c.isValid(2))return c;
        if(c!=null){try{c.close();}catch(SQLException ignored){}}
        return DriverManager.getConnection(url,user,password);
    }

    private void release(Connection c){
        if(c==null)return;
        if(pool.size()>=POOL_SIZE){try{c.close();}catch(SQLException ignored){}}else pool.offer(c);
    }
}