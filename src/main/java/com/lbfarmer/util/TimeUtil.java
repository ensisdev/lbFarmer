package com.lbfarmer.util;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Duration conversion and compact display helpers. */
public final class TimeUtil {
    private TimeUtil(){}
    public static long toTicks(Duration d){if(d.isNegative())throw new IllegalArgumentException("negative duration");return Math.max(0,d.toMillis()/50);}
    public static String format(Duration duration){long seconds=Math.max(0,duration.getSeconds());long days=seconds/86400;seconds%=86400;long hours=seconds/3600;seconds%=3600;long minutes=seconds/60;seconds%=60;List<String> p=new ArrayList<>();if(days>0)p.add(days+"d");if(hours>0)p.add(hours+"h");if(minutes>0)p.add(minutes+"m");if(seconds>0||p.isEmpty())p.add(seconds+"s");return String.join(" ",p);}
}
