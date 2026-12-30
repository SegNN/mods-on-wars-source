package ivf.forge.vehicle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "ivf"
)
public final class VehicleMarkings {
   public static final int MAX = 16;
   public static final int MAX_TEXT = 4;
   public static final String TAG = "IvfMarkings";
   public static final double REACH = 16.0;
   public static final long TICKET_TICKS = 18000L;
   public static final String LATIN = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
   public static final String DIGITS = "0123456789";
   public static final String CYRILLIC = "БГДЖЗИЙЛПУФЦЧШЩЪЫЬЭЮЯ";
   public static final String SYMBOLS = "▲▼■●◆✚★⌃⌄→▬▮╱•‖︽⬢⬟◐◉⊕⊗▣✖≡⦀◢✦✳⌖⋈✠";
   public static final String[] PICTOGRAM_IDS = new String[]{
      "skull",
      "swords",
      "lightning",
      "flame",
      "parachute",
      "anchor",
      "wings",
      "crown",
      "shield",
      "eagle",
      "paw",
      "wolf",
      "tank",
      "helicopter",
      "jet",
      "quadcopter",
      "delta_drone",
      "missile",
      "bomb",
      "grenade",
      "bullseye",
      "reticle",
      "radiation",
      "gear",
      "spade",
      "heart",
      "club",
      "diamond",
      "tryzub",
      "allied_star",
      "bat",
      "snowflake"
   };
   public static final String[] EMBLEM_IDS = new String[]{
      "ua_coat",
      "ua_roundel",
      "ru_star",
      "red_star",
      "de_cross",
      "us_star",
      "us_roundel",
      "gb_roundel",
      "fr_roundel",
      "pl_checker",
      "it_roundel",
      "nl_roundel",
      "fi_roundel",
      "se_roundel",
      "no_roundel",
      "dk_roundel",
      "il_star",
      "jp_roundel",
      "tr_roundel",
      "cz_roundel",
      "ca_roundel",
      "ge_cross",
      "gr_roundel",
      "ro_roundel",
      "es_roundel",
      "lv_roundel",
      "ee_triangle",
      "nato",
      "cn_star"
   };
   public static final String[] FLAG_IDS = new String[]{
      "ua_flag",
      "ru_flag",
      "de_flag",
      "us_flag",
      "gb_flag",
      "fr_flag",
      "pl_flag",
      "it_flag",
      "nl_flag",
      "fi_flag",
      "se_flag",
      "no_flag",
      "dk_flag",
      "il_flag",
      "jp_flag",
      "cn_flag",
      "tr_flag",
      "cz_flag",
      "ca_flag",
      "ge_flag",
      "lt_flag",
      "lv_flag",
      "ee_flag",
      "ro_flag",
      "gr_flag",
      "es_flag",
      "eu_flag",
      "nato_flag",
      "pirate_flag"
   };
   public static final String PICTOGRAMS = run(57600, PICTOGRAM_IDS.length);
   public static final String EMBLEMS = run(57856, EMBLEM_IDS.length);
   public static final String FLAGS = run(58112, FLAG_IDS.length);
   public static final String GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789БГДЖЗИЙЛПУФЦЧШЩЪЫЬЭЮЯ▲▼■●◆✚★⌃⌄→▬▮╱•‖︽⬢⬟◐◉⊕⊗▣✖≡⦀◢✦✳⌖⋈✠" + PICTOGRAMS;
   public static final String COLOURED = EMBLEMS + FLAGS;
   private static final String CYRILLIC_AS = "АВЕЁКМНОРСТХ";
   private static final String LATIN_FOR = "ABEEKMHOPCTX";
   public static final int FRAME_NONE = 0;
   public static final int FRAME_SQUARE = 1;
   public static final int FRAME_CIRCLE = 2;
   public static final int FRAME_TRIANGLE = 3;
   public static final int FRAME_TRIANGLE_DOWN = 4;
   public static final int FRAME_DIAMOND = 5;
   public static final int FRAMES = 6;
   public static final int[] COLORS = new int[]{15922412, 1711134, 13117482, 15778841, 15234076, 2381768, 6273262, 4102714, 7039548, 13220746};
   public static final float PX = 0.0625F;
   public static final float MIN_SIZE = 0.1875F;
   public static final float MAX_SIZE = 4.0F;
   public static final float DEFAULT_SIZE = 0.875F;
   public static final float REACH_POINT = 16.0F;
   private List<VehicleMarkings.Marking> signs = List.of();
   public static volatile BiFunction<ServerPlayer, Entity, String> gate = null;
   public static volatile BiConsumer<Entity, CompoundTag> listener = null;
   public static volatile BiFunction<ServerPlayer, Integer, String> charge = null;
   private static final Map<UUID, VehicleMarkings.Ticket> TICKETS = new HashMap<>();
   private static final Map<UUID, Long> LAST_SET = new HashMap<>();

   public List<VehicleMarkings.Marking> signs() {
      return this.signs;
   }

   public boolean isEmpty() {
      return this.signs.isEmpty();
   }

   public boolean replace(List<VehicleMarkings.Marking> list) {
      ArrayList<VehicleMarkings.Marking> kept = new ArrayList<>();

      for (VehicleMarkings.Marking m : list) {
         if (m != null && m.visible() && kept.size() < 16) {
            kept.add(m);
         }
      }

      List<VehicleMarkings.Marking> next = List.copyOf(kept);
      if (next.equals(this.signs)) {
         return false;
      } else {
         this.signs = next;
         return true;
      }
   }

   public static String clean(String text) {
      if (text == null) {
         return "";
      } else {
         StringBuilder out = new StringBuilder();
         String upper = text.toUpperCase(Locale.ROOT);

         for (int i = 0; i < upper.length() && out.length() < 4; i++) {
            char c = upper.charAt(i);
            int as = "АВЕЁКМНОРСТХ".indexOf(c);
            if (as >= 0) {
               c = "ABEEKMHOPCTX".charAt(as);
            }

            if (GLYPHS.indexOf(c) >= 0 || COLOURED.indexOf(c) >= 0) {
               out.append(c);
            }
         }

         return out.toString();
      }
   }

   private static String run(int first, int count) {
      StringBuilder out = new StringBuilder(count);

      for (int i = 0; i < count; i++) {
         out.append((char)(first + i));
      }

      return out.toString();
   }

   public static String nameKey(char c) {
      int i = PICTOGRAMS.indexOf(c);
      if (i >= 0) {
         return "marking.ivf." + PICTOGRAM_IDS[i];
      } else {
         i = EMBLEMS.indexOf(c);
         if (i >= 0) {
            return "marking.ivf." + EMBLEM_IDS[i];
         } else {
            i = FLAGS.indexOf(c);
            return i >= 0 ? "marking.ivf." + FLAG_IDS[i] : null;
         }
      }
   }

   private static float finite(float v, float limit) {
      return Float.isFinite(v) ? Math.max(-limit, Math.min(limit, v)) : 0.0F;
   }

   private static float wrap(float deg) {
      float d = deg % 360.0F;
      if (d >= 180.0F) {
         d -= 360.0F;
      }

      if (d < -180.0F) {
         d += 360.0F;
      }

      return d;
   }

   public CompoundTag tag() {
      CompoundTag t = new CompoundTag();
      if (this.signs.isEmpty()) {
         return t;
      } else {
         ListTag list = new ListTag();

         for (VehicleMarkings.Marking m : this.signs) {
            list.add(m.save());
         }

         t.put("Signs", list);
         return t;
      }
   }

   public static List<VehicleMarkings.Marking> fromTag(CompoundTag t) {
      if (t != null && t.contains("Signs", 9)) {
         ListTag list = t.getList("Signs", 10);
         ArrayList<VehicleMarkings.Marking> out = new ArrayList<>();

         for (int i = 0; i < list.size() && out.size() < 16; i++) {
            VehicleMarkings.Marking m = VehicleMarkings.Marking.load(list.getCompound(i));
            if (m.visible()) {
               out.add(m);
            }
         }

         return out;
      } else {
         return List.of();
      }
   }

   public void save(CompoundTag vehicle) {
      if (this.signs.isEmpty()) {
         vehicle.remove("IvfMarkings");
      } else {
         vehicle.put("IvfMarkings", this.tag());
      }
   }

   public void load(CompoundTag vehicle) {
      this.replace(fromTag(vehicle.getCompound("IvfMarkings")));
   }

   public static void write(FriendlyByteBuf b, List<VehicleMarkings.Marking> list) {
      b.writeVarInt(Math.min(16, list.size()));

      for (int i = 0; i < list.size() && i < 16; i++) {
         VehicleMarkings.Marking m = list.get(i);
         b.writeByte(m.body());
         b.writeUtf(m.text(), 16);
         b.writeByte(m.frame());
         b.writeInt(m.color());
         b.writeFloat(m.x());
         b.writeFloat(m.y());
         b.writeFloat(m.z());
         b.writeFloat(m.nx());
         b.writeFloat(m.ny());
         b.writeFloat(m.nz());
         b.writeFloat(m.size());
         b.writeFloat(m.rot());
         b.writeBoolean(m.mirrored());
      }
   }

   public static List<VehicleMarkings.Marking> read(FriendlyByteBuf b) {
      int count = b.readVarInt();
      if (count >= 0 && count <= 16) {
         ArrayList<VehicleMarkings.Marking> out = new ArrayList<>(count);

         for (int i = 0; i < count; i++) {
            out.add(
               new VehicleMarkings.Marking(
                  b.readUnsignedByte(),
                  b.readUtf(16),
                  b.readUnsignedByte(),
                  b.readInt(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readBoolean()
               )
            );
         }

         return out;
      } else {
         throw new IllegalArgumentException("Markings");
      }
   }

   public static int added(List<VehicleMarkings.Marking> old, List<VehicleMarkings.Marking> now) {
      ArrayList<String> have = new ArrayList<>();

      for (VehicleMarkings.Marking m : old) {
         if (m.visible()) {
            have.add(m.frame() + "|" + m.text());
         }
      }

      int n = 0;

      for (VehicleMarkings.Marking mx : now) {
         if (mx.visible() && !have.remove(mx.frame() + "|" + mx.text())) {
            n++;
         }
      }

      return n;
   }

   public static boolean paintable(Entity e) {
      return (e instanceof HumveeEntity || e instanceof Bmp2Entity) && !e.isRemoved();
   }

   public static boolean kitInHand(Player p) {
      return p.getAbilities().instabuild
         || VehicleRegistry.isMarkingKit(p.getItemInHand(InteractionHand.MAIN_HAND))
         || VehicleRegistry.isMarkingKit(p.getItemInHand(InteractionHand.OFF_HAND));
   }

   static boolean inReach(Player p, Entity e) {
      double r = 16.0 + e.getBbWidth() * 0.5;
      return p.level() == e.level() && p.distanceToSqr(e) <= r * r;
   }

   private static String refusal(ServerPlayer p, Entity e) {
      BiFunction<ServerPlayer, Entity, String> g = gate;
      if (g == null) {
         return null;
      } else {
         try {
            return g.apply(p, e);
         } catch (RuntimeException var4) {
            return null;
         }
      }
   }

   public static String open(ServerPlayer p, Entity e, boolean ticket) {
      if (!paintable(e)) {
         return "message.ivf.markings.cannot";
      } else if (!(e instanceof VehicleMarkings.Carrier c)) {
         return "message.ivf.markings.cannot";
      } else {
         if (!ticket) {
            if (p.getVehicle() != null) {
               return "message.ivf.markings.inside";
            }

            if (!kitInHand(p) || !inReach(p, e)) {
               return "message.ivf.markings.cannot";
            }
         }

         String no = refusal(p, e);
         if (no != null) {
            return no;
         } else {
            if (ticket) {
               TICKETS.put(p.getUUID(), new VehicleMarkings.Ticket(e.getUUID(), p.level().getGameTime() + 18000L));
            }

            if (p.connection != null) {
               MarkingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new MarkingNetwork.Open(e.getId(), c.markings().signs()));
            }

            return null;
         }
      }
   }

   static void request(ServerPlayer p, int entity, List<VehicleMarkings.Marking> list) {
      Entity e = p.level().getEntity(entity);
      if (paintable(e) && e instanceof VehicleMarkings.Carrier c) {
         long now = p.level().getGameTime();
         Long last = LAST_SET.get(p.getUUID());
         if (last == null || now - last >= 10L || now < last) {
            LAST_SET.put(p.getUUID(), now);
            VehicleMarkings.Ticket t = TICKETS.get(p.getUUID());
            boolean ticket = t != null && t.vehicle().equals(e.getUUID()) && now <= t.until();
            if (ticket || kitInHand(p) && inReach(p, e)) {
               String no = refusal(p, e);
               if (no != null) {
                  p.displayClientMessage(text(no), true);
               } else {
                  int fresh = added(c.markings().signs(), list);
                  BiFunction<ServerPlayer, Integer, String> cost = charge;
                  if (fresh > 0 && cost != null) {
                     no = cost.apply(p, fresh);
                     if (no != null) {
                        p.displayClientMessage(text(no), true);
                        return;
                     }
                  }

                  if (c.markings().replace(list)) {
                     changed(e);
                     BiConsumer<Entity, CompoundTag> l = listener;
                     if (l != null) {
                        try {
                           l.accept(e, c.markings().tag());
                        } catch (RuntimeException var15) {
                        }
                     }

                     p.level().playSound(null, e.getX(), e.getY() + 1.5, e.getZ(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 0.9F);
                  }
               }
            }
         }
      }
   }

   public static boolean set(Entity e, List<VehicleMarkings.Marking> list) {
      if (!(e instanceof VehicleMarkings.Carrier c && !e.level().isClientSide)) {
         return false;
      } else if (!c.markings().replace(list)) {
         return false;
      } else {
         changed(e);
         return true;
      }
   }

   public static void changed(Entity e) {
      if (e instanceof VehicleMarkings.Carrier c && !e.level().isClientSide && e.isAddedToWorld()) {
         MarkingNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> e), new MarkingNetwork.Sync(e.getId(), c.markings().signs()));
      }
   }

   public static void track(ServerPlayer p, Entity e) {
      if (e instanceof VehicleMarkings.Carrier c && !c.markings().isEmpty() && p.connection != null) {
         MarkingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new MarkingNetwork.Sync(e.getId(), c.markings().signs()));
      }
   }

   private static Component text(String key) {
      return key.startsWith("message.") ? Component.translatable(key).withStyle(ChatFormatting.YELLOW) : Component.literal(key).withStyle(ChatFormatting.YELLOW);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void interact(EntityInteract e) {
      if (use(e.getEntity(), e.getTarget(), e.getHand())) {
         e.setCanceled(true);
         e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
         if (!e.getLevel().isClientSide && e.getEntity() instanceof ServerPlayer p) {
            String no = open(p, e.getTarget(), false);
            if (no != null) {
               p.displayClientMessage(text(no), true);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void interactAt(EntityInteractSpecific e) {
      if (use(e.getEntity(), e.getTarget(), e.getHand())) {
         e.setCanceled(true);
         e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
      }
   }

   private static boolean use(Player p, Entity target, InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND && VehicleRegistry.isMarkingKit(p.getMainHandItem()) && target instanceof VehicleMarkings.Carrier && paintable(target);
   }

   public interface Carrier extends HitMarks.Carrier {
      VehicleMarkings markings();
   }

   public record Marking(
      int body, String text, int frame, int color, float x, float y, float z, float nx, float ny, float nz, float size, float rot, boolean mirrored
   ) {
      public Marking(
         int body, String text, int frame, int color, float x, float y, float z, float nx, float ny, float nz, float size, float rot, boolean mirrored
      ) {
         body = Math.max(0, Math.min(15, body));
         text = VehicleMarkings.clean(text);
         frame = Math.max(0, Math.min(5, frame));
         color &= 16777215;
         x = VehicleMarkings.finite(x, 16.0F);
         y = VehicleMarkings.finite(y, 16.0F);
         z = VehicleMarkings.finite(z, 16.0F);
         float ax = VehicleMarkings.finite(nx, 1.0F);
         float ay = VehicleMarkings.finite(ny, 1.0F);
         float az = VehicleMarkings.finite(nz, 1.0F);
         float n = (float)Math.sqrt(ax * ax + ay * ay + az * az);
         if (n < 1.0E-4F) {
            nx = 0.0F;
            ny = 0.0F;
            nz = -1.0F;
         } else {
            nx = ax / n;
            ny = ay / n;
            nz = az / n;
         }

         size = Math.max(0.1875F, Math.min(4.0F, Float.isFinite(size) ? size : 0.875F));
         rot = Float.isFinite(rot) ? VehicleMarkings.wrap(rot) : 0.0F;
         this.body = body;
         this.text = text;
         this.frame = frame;
         this.color = color;
         this.x = x;
         this.y = y;
         this.z = z;
         this.nx = nx;
         this.ny = ny;
         this.nz = nz;
         this.size = size;
         this.rot = rot;
         this.mirrored = mirrored;
      }

      public boolean visible() {
         return !this.text.isEmpty() || this.frame != 0;
      }

      public boolean twinned() {
         return this.mirrored && Math.abs(this.x) > 0.09375F;
      }

      public VehicleMarkings.Marking at(int body, float x, float y, float z, float nx, float ny, float nz) {
         return new VehicleMarkings.Marking(body, this.text, this.frame, this.color, x, y, z, nx, ny, nz, this.size, this.rot, this.mirrored);
      }

      public VehicleMarkings.Marking withText(String t) {
         return new VehicleMarkings.Marking(
            this.body, t, this.frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, this.rot, this.mirrored
         );
      }

      public VehicleMarkings.Marking withFrame(int f) {
         return new VehicleMarkings.Marking(
            this.body, this.text, f, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, this.rot, this.mirrored
         );
      }

      public VehicleMarkings.Marking withColor(int c) {
         return new VehicleMarkings.Marking(
            this.body, this.text, this.frame, c, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, this.rot, this.mirrored
         );
      }

      public VehicleMarkings.Marking withSize(float s) {
         return new VehicleMarkings.Marking(
            this.body, this.text, this.frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, s, this.rot, this.mirrored
         );
      }

      public VehicleMarkings.Marking withRot(float r) {
         return new VehicleMarkings.Marking(
            this.body, this.text, this.frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, r, this.mirrored
         );
      }

      public VehicleMarkings.Marking withMirrored(boolean m) {
         return new VehicleMarkings.Marking(
            this.body, this.text, this.frame, this.color, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.size, this.rot, m
         );
      }

      public VehicleMarkings.Marking twin() {
         return new VehicleMarkings.Marking(
            this.body, this.text, this.frame, this.color, -this.x, this.y, this.z, -this.nx, this.ny, this.nz, this.size, -this.rot, false
         );
      }

      public CompoundTag save() {
         CompoundTag t = new CompoundTag();
         if (this.body != 0) {
            t.putByte("Body", (byte)this.body);
         }

         t.putString("Text", this.text);
         if (this.frame != 0) {
            t.putByte("Frame", (byte)this.frame);
         }

         t.putInt("Color", this.color);
         t.putFloat("X", this.x);
         t.putFloat("Y", this.y);
         t.putFloat("Z", this.z);
         t.putFloat("NX", this.nx);
         t.putFloat("NY", this.ny);
         t.putFloat("NZ", this.nz);
         t.putFloat("Size", this.size);
         if (this.rot != 0.0F) {
            t.putFloat("Rot", this.rot);
         }

         if (this.mirrored) {
            t.putBoolean("Mirrored", true);
         }

         return t;
      }

      public static VehicleMarkings.Marking load(CompoundTag t) {
         return new VehicleMarkings.Marking(
            t.getByte("Body"),
            t.getString("Text"),
            t.getByte("Frame"),
            t.getInt("Color"),
            t.getFloat("X"),
            t.getFloat("Y"),
            t.getFloat("Z"),
            t.getFloat("NX"),
            t.getFloat("NY"),
            t.getFloat("NZ"),
            t.contains("Size", 5) ? t.getFloat("Size") : 0.875F,
            t.getFloat("Rot"),
            t.getBoolean("Mirrored")
         );
      }
   }

   private record Ticket(UUID vehicle, long until) {
   }
}
