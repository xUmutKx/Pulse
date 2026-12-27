package android.opengl;
import java.nio.*;
public class GLES20 {
 public static final int GL_TRIANGLES=4;
 public static final int GL_FLOAT=5126;
 public static final int GL_BYTE=5120;
 public static final int GL_UNSIGNED_BYTE=5121;
 public static final int GL_ARRAY_BUFFER=34962;
 public static final int GL_STATIC_DRAW=35044;
 public static final int GL_DYNAMIC_DRAW=35048;
 public static final int GL_TEXTURE_2D=3553;
 public static final int GL_TEXTURE0=33984;
 public static final int GL_TEXTURE1=33985;
 public static final int GL_FRAMEBUFFER=36160;
 public static final int GL_RENDERBUFFER=36161;
 public static final int GL_COLOR_ATTACHMENT0=36064;
 public static final int GL_DEPTH_ATTACHMENT=36096;
 public static final int GL_FRAMEBUFFER_COMPLETE=36053;
 public static final int GL_DEPTH_COMPONENT16=33189;
 public static final int GL_RGBA=6408;
 public static final int GL_LINEAR=9729;
 public static final int GL_NEAREST=9728;
 public static final int GL_LINEAR_MIPMAP_LINEAR=9987;
 public static final int GL_TEXTURE_MIN_FILTER=10241;
 public static final int GL_TEXTURE_MAG_FILTER=10240;
 public static final int GL_TEXTURE_WRAP_S=10242;
 public static final int GL_TEXTURE_WRAP_T=10243;
 public static final int GL_CLAMP_TO_EDGE=33071;
 public static final int GL_REPEAT=10497;
 public static final int GL_UNPACK_ALIGNMENT=3317;
 public static final int GL_VERTEX_SHADER=35633;
 public static final int GL_FRAGMENT_SHADER=35632;
 public static final int GL_COLOR_BUFFER_BIT=16384;
 public static final int GL_DEPTH_BUFFER_BIT=256;
 public static final int GL_DEPTH_TEST=2929;
 public static final int GL_BLEND=3042;
 public static final int GL_SCISSOR_TEST=3089;
 public static final int GL_SRC_ALPHA=770;
 public static final int GL_ONE_MINUS_SRC_ALPHA=771;
 public static final int GL_ZERO=0;
 public static final int GL_ONE=1;
 public static final int GL_LESS=513;
 public static final int GL_LEQUAL=515;
 public static final int GL_POLYGON_OFFSET_FILL=32823;
 public static final int GL_CULL_FACE=2884;
 public static void glReadPixels(int a,int b,int c,int d,int e,int f,java.nio.Buffer g){ G.rec("glReadPixels",a,b,c,d); }
 public static void glActiveTexture(int a){ G.rec("glActiveTexture",a); }
 public static void glAttachShader(int a,int b){ G.rec("glAttachShader",a,b); }
 public static void glBindAttribLocation(int a,int b,String c){ G.rec("glBindAttribLocation",a,b,c); }
 public static void glBindBuffer(int a,int b){ G.rec("glBindBuffer",a,b); }
 public static void glBindFramebuffer(int a,int b){ G.rec("glBindFramebuffer",a,b); }
 public static void glBindRenderbuffer(int a,int b){ G.rec("glBindRenderbuffer",a,b); }
 public static void glBindTexture(int a,int b){ G.rec("glBindTexture",a,b); }
 public static void glBlendFuncSeparate(int a,int b,int c,int d){ G.rec("glBlendFuncSeparate",a,b,c,d); }
 public static void glClear(int a){ G.rec("glClear",a); }
 public static void glClearColor(float a,float b,float c,float d){ G.rec("glClearColor",a,b,c,d); }
 public static void glColorMask(boolean a,boolean b,boolean c,boolean d){ G.rec("glColorMask",a,b,c,d); }
 public static void glCompileShader(int a){ G.rec("glCompileShader",a); }
 public static void glDeleteShader(int a){ G.rec("glDeleteShader",a); }
 public static void glDepthFunc(int a){ G.rec("glDepthFunc",a); }
 public static void glDepthMask(boolean a){ G.rec("glDepthMask",a); }
 public static void glDisable(int a){ G.rec("glDisable",a); }
 public static void glDisableVertexAttribArray(int a){ G.rec("glDisableVertexAttribArray",a); }
 public static void glDrawArrays(int a,int b,int c){ G.rec("glDrawArrays",a,b,c); }
 public static void glEnable(int a){ G.rec("glEnable",a); }
 public static void glEnableVertexAttribArray(int a){ G.rec("glEnableVertexAttribArray",a); }
 public static void glFramebufferRenderbuffer(int a,int b,int c,int d){ G.rec("glFramebufferRenderbuffer",a,b,c,d); }
 public static void glFramebufferTexture2D(int a,int b,int c,int d,int e){ G.rec("glFramebufferTexture2D",a,b,c,d,e); }
 public static void glGenerateMipmap(int a){ G.rec("glGenerateMipmap",a); }
 public static void glLinkProgram(int a){ G.rec("glLinkProgram",a); }
 public static void glPixelStorei(int a,int b){ G.rec("glPixelStorei",a,b); }
 public static void glPolygonOffset(float a,float b){ G.rec("glPolygonOffset",a,b); }
 public static void glRenderbufferStorage(int a,int b,int c,int d){ G.rec("glRenderbufferStorage",a,b,c,d); }
 public static void glScissor(int a,int b,int c,int d){ G.rec("glScissor",a,b,c,d); }
 public static void glShaderSource(int a,String b){ G.rec("glShaderSource",a,b); }
 public static void glTexParameteri(int a,int b,int c){ G.rec("glTexParameteri",a,b,c); }
 public static void glTexParameterf(int a,int b,float c){}
 public static void glUniform1f(int a,float b){ G.rec("glUniform1f",a,b); }
 public static void glUniform1i(int a,int b){ G.rec("glUniform1i",a,b); }
 public static void glUniform2f(int a,float b,float c){ G.rec("glUniform2f",a,b,c); }
 public static void glUniform3f(int a,float b,float c,float d){ G.rec("glUniform3f",a,b,c,d); }
 public static void glUniform4f(int a,float b,float c,float d,float e){ G.rec("glUniform4f",a,b,c,d,e); }
 public static void glUseProgram(int a){ G.rec("glUseProgram",a); }
 public static void glVertexAttribPointer(int a,int b,int c,boolean d,int e,int f){ G.rec("glVertexAttribPointer",a,b,c,d,e,f); }
 public static void glViewport(int a,int b,int c,int d){ G.rec("glViewport",a,b,c,d); }
 public static void glGenBuffers(int n,int[] a,int o){ for(int i=0;i<n;i++){a[o+i]=++G.ids; G.rec("glGenBuffers",a[o+i]);} }
 public static void glDeleteBuffers(int n,int[] a,int o){ for(int i=0;i<n;i++) G.rec("glDeleteBuffers",a[o+i]); }
 public static void glGenTextures(int n,int[] a,int o){ for(int i=0;i<n;i++){a[o+i]=++G.ids; G.rec("glGenTextures",a[o+i]);} }
 public static void glDeleteTextures(int n,int[] a,int o){ for(int i=0;i<n;i++) G.rec("glDeleteTextures",a[o+i]); }
 public static void glGenFramebuffers(int n,int[] a,int o){ for(int i=0;i<n;i++){a[o+i]=++G.ids; G.rec("glGenFramebuffers",a[o+i]);} }
 public static void glDeleteFramebuffers(int n,int[] a,int o){ for(int i=0;i<n;i++) G.rec("glDeleteFramebuffers",a[o+i]); }
 public static void glGenRenderbuffers(int n,int[] a,int o){ for(int i=0;i<n;i++){a[o+i]=++G.ids; G.rec("glGenRenderbuffers",a[o+i]);} }
 public static void glDeleteRenderbuffers(int n,int[] a,int o){ for(int i=0;i<n;i++) G.rec("glDeleteRenderbuffers",a[o+i]); }
 public static void glUniform1fv(int a,int c,float[] v,int o){ G.rec("glUniform1fv",a,java.util.Arrays.copyOfRange(v,o,o+c*1)); }
 public static void glUniform2fv(int a,int c,float[] v,int o){ G.rec("glUniform2fv",a,java.util.Arrays.copyOfRange(v,o,o+c*2)); }
 public static void glUniform3fv(int a,int c,float[] v,int o){ G.rec("glUniform3fv",a,java.util.Arrays.copyOfRange(v,o,o+c*3)); }
 public static void glUniform4fv(int a,int c,float[] v,int o){ G.rec("glUniform4fv",a,java.util.Arrays.copyOfRange(v,o,o+c*4)); }
 public static void glUniformMatrix4fv(int a,int c,boolean t,float[] v,int o){ G.rec("glUniformMatrix4fv",a,java.util.Arrays.copyOfRange(v,o,o+16)); }
 public static int glCreateProgram(){ G.rec("glCreateProgram",++G.ids); return G.ids; }
 public static int glCreateShader(int t){ G.rec("glCreateShader",++G.ids,t); return G.ids; }
 public static int glGetUniformLocation(int p,String n){ G.rec("glGetUniformLocation",++G.ids,p,n); return G.ids; }
 public static int glCheckFramebufferStatus(int a){ return GL_FRAMEBUFFER_COMPLETE; }
 public static void glBufferData(int t,int n,Buffer b,int u){ G.rec("glBufferData",t,n,G.blob(b,n),u); }
 public static void glBufferSubData(int t,int o,int n,Buffer b){ G.rec("glBufferSubData",t,o,n,G.blob(b,n)); }
 public static void glTexImage2D(int a,int b,int c,int w,int h,int d,int e,int f,Buffer x){ G.rec("glTexImage2D",w,h,x==null?-1:G.blob(x,w*h*4)); }
 public static final int GL_EXTENSIONS=7939, GL_DEPTH_COMPONENT=6402, GL_UNSIGNED_INT=5125; public static String glGetString(int a){ return ""; }
}
