package android.opengl;
import java.nio.*; import java.io.*;
public class G { public static int ids=0; public static StringBuilder sb=new StringBuilder(); public static OutputStream bin; static long at=0; public static boolean draws=true; static int fb=0; public static int pic=-1;
 static String q(String s){ StringBuilder o=new StringBuilder("\""); for(char c:s.toCharArray()){ if(c=='"'||c=='\\') o.append('\\').append(c); else if(c=='\n') o.append("\\n"); else o.append(c);} return o.append('"').toString(); }
 public static void rec(Object... a){ if(a[0].equals("glBindFramebuffer")) fb=(Integer)a[2]; if(!draws&&a[0].equals("glDrawArrays")&&(fb==0||fb==pic)) return; if(!draws&&((String)a[0]).startsWith("glUniform")&&(fb==0||fb==pic)) return;
  sb.append('['); for(int i=0;i<a.length;i++){ if(i>0) sb.append(','); Object x=a[i]; if(x instanceof String) sb.append(q((String)x)); else if(x instanceof float[]){ sb.append('['); float[] f=(float[])x; for(int j=0;j<f.length;j++){ if(j>0) sb.append(','); sb.append(f[j]); } sb.append(']'); } else sb.append(x); } sb.append("],\n"); }
 public static long blob(Buffer b,int n){ if(b==null) return -1; try{ ByteBuffer d=((ByteBuffer)b).duplicate(); byte[] x=new byte[n]; d.position(0); d.limit(Math.min(n,d.capacity())); d.get(x,0,d.remaining()); bin.write(x); long r=at; at+=n; return r; }catch(IOException e){ throw new RuntimeException(e);} } }
