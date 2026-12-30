package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.ShapeResult;
import ivf.shaded.stephengold.joltjni.ShapeSettingsRefC;

public interface ConstShapeSettings extends ConstSerializableObject {
   ShapeResult create();

   int getRefCount();

   ShapeSettingsRefC toRefC();
}
