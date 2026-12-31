import ivf.physics.backend.JoltRuntime;
import ivf.shaded.stephengold.joltjni.SphereShape;
public class MacPhysicsCheck {
 public static void main(String[] args) {
  JoltRuntime.initialize();
  var sphere=new SphereShape(1.25f);
  if(sphere.getRadius()!=1.25f)throw new AssertionError();
  if(!JoltRuntime.buildType().endsWith("Dp"))throw new AssertionError();
  System.out.println("MAC PHYSICS OK "+System.getProperty("os.arch")+" "+JoltRuntime.loadedSource()+" "+JoltRuntime.buildType());
 }
}