package android.opengl; import javax.microedition.khronos.egl.EGLConfig; import javax.microedition.khronos.opengles.GL10;
public class GLSurfaceView { public interface Renderer { void onSurfaceCreated(GL10 g,EGLConfig c); void onSurfaceChanged(GL10 g,int w,int h); void onDrawFrame(GL10 g); } }
