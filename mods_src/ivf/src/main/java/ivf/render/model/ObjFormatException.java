package ivf.render.model;

import java.io.IOException;

public final class ObjFormatException extends IOException {
   private static final long serialVersionUID = 1L;

   public ObjFormatException(String source, int line, String message) {
      super(source + ":" + line + ": " + message);
   }
}
