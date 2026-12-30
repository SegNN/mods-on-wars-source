package com.flpv.client.graffiti;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public final class PaintContainer {
   private static final byte[] MAGIC = new byte[]{70, 80, 84, 49};

   private PaintContainer() {
   }

   public static byte[] encode(Map<String, byte[]> var0) {
      try {
         ByteArrayOutputStream var1 = new ByteArrayOutputStream();
         DataOutputStream var2 = new DataOutputStream(var1);
         var2.write(MAGIC);
         var2.writeShort(var0.size());

         for (Entry var4 : var0.entrySet()) {
            var2.writeUTF((String)var4.getKey());
            var2.writeInt(((byte[])var4.getValue()).length);
            var2.write((byte[])var4.getValue());
         }

         return var1.toByteArray();
      } catch (IOException var5) {
         return new byte[0];
      }
   }

   public static Map<String, byte[]> decode(byte[] var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (var0 != null && var0.length >= 6) {
         try {
            DataInputStream var2 = new DataInputStream(new ByteArrayInputStream(var0));
            byte[] var3 = new byte[4];
            var2.readFully(var3);
            if (var3[0] == MAGIC[0] && var3[1] == MAGIC[1] && var3[2] == MAGIC[2] && var3[3] == MAGIC[3]) {
               int var4 = var2.readUnsignedShort();

               for (int var5 = 0; var5 < var4; var5++) {
                  String var6 = var2.readUTF();
                  int var7 = var2.readInt();
                  if (var7 < 0 || var7 > var0.length) {
                     return var1;
                  }

                  byte[] var8 = new byte[var7];
                  var2.readFully(var8);
                  var1.put(var6, var8);
               }

               return var1;
            } else {
               return var1;
            }
         } catch (IOException var9) {
            return var1;
         }
      } else {
         return var1;
      }
   }
}
