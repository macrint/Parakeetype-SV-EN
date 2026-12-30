package android.util;
public class Log{
 public static int i(String t,String s){return 0;}
 public static int w(String t,String s){System.out.println(s);return 0;}
 public static int d(String t,String s){return 0;}
 public static int e(String t,String s,Throwable e){e.printStackTrace(); return 0;}
}
