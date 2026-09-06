package com.lbfarmer.farmer;

import java.util.Arrays;

/**
 * Rolling 60-minute production window for a farmer.
 *
 * <p>Collected item amounts are bucketed per epoch minute into a fixed
 * {@code long[60]} ring (index = epochMinute % 60). Rates are extrapolated
 * from whatever was collected inside this window.</p>
 *
 * <p>Not internally synchronized: every call happens under the owning
 * {@link Farmer}'s monitor ({@code addStock} is synchronized), so the
 * implementation stays deliberately simple.</p>
 */
public final class ProductionWindow{
    public static final int MINUTES=60;
    private static final long NO_ANCHOR=-1L;
    private final long[] buckets=new long[MINUTES];
    private long anchorMinute=NO_ANCHOR;
    private long lastMinute=NO_ANCHOR;

    /** Records an accepted item amount at the given wall-clock time. */
    public void record(long accepted,long nowMillis){
        if(accepted<=0)return;
        long currentMinute=Math.floorDiv(nowMillis,60_000L);
        if(anchorMinute==NO_ANCHOR){
            anchorMinute=currentMinute;
            lastMinute=currentMinute;
        }else if(currentMinute<anchorMinute){
            // Clock went backwards past the window anchor: ignore the record
            // rather than corrupting the ring; the items are still in stock.
            return;
        }else if(currentMinute>lastMinute){
            // Advance the minute pointer, zeroing every bucket we pass.
            // Cap at one full ring so a long gap clears everything exactly once.
            long steps=Math.min(currentMinute-lastMinute,MINUTES);
            for(long minute=lastMinute+1;minute<=lastMinute+steps;minute++)buckets[(int)Math.floorMod(minute,MINUTES)]=0L;
            lastMinute=currentMinute;
        }
        buckets[(int)Math.floorMod(currentMinute,MINUTES)]+=accepted;
    }

    /** Total items currently inside the window. */
    public long total(){
        long sum=0L;
        for(long value:buckets)sum+=value;
        return sum;
    }

    /** Average items per minute over the elapsed part of the window (max 60). */
    public double perMinute(long nowMillis){
        if(anchorMinute==NO_ANCHOR)return 0.0;
        long currentMinute=Math.floorDiv(nowMillis,60_000L);
        long elapsed=currentMinute-anchorMinute+1;
        if(elapsed<1)elapsed=1;
        if(elapsed>MINUTES)elapsed=MINUTES;
        return (double)total()/elapsed;
    }

    public double perHour(long nowMillis){return perMinute(nowMillis)*60.0;}

    public double perDay(long nowMillis){return perMinute(nowMillis)*1440.0;}

    /** Restores persisted state; {@code values} is indexed by epochMinute % 60. */
    public void restore(long anchor,long[] values){
        reset();
        if(anchor<0||values==null)return;
        anchorMinute=anchor;
        lastMinute=anchor;
        int count=Math.min(values.length,MINUTES);
        for(int i=0;i<count;i++)buckets[i]=Math.max(0L,values[i]);
    }

    public void reset(){
        Arrays.fill(buckets,0L);
        anchorMinute=NO_ANCHOR;
        lastMinute=NO_ANCHOR;
    }

    public boolean isEmpty(){return anchorMinute==NO_ANCHOR||total()==0L;}

    /** Anchor epoch minute, or -1 when the window never recorded anything. */
    public long anchorMinute(){return anchorMinute;}

    /** Defensive copy of the 60 bucket values for serialization. */
    public long[] buckets(){return buckets.clone();}
}
