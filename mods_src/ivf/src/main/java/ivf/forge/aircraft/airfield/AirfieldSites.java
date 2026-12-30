package ivf.forge.aircraft.airfield;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class AirfieldSites extends SavedData {
   public static final int LIMIT = 4096;
   private final Map<Long, AirfieldSites.Site> sites = new LinkedHashMap<>();
   private ServerLevel level;

   private AirfieldSites() {
   }

   public static AirfieldSites get(ServerLevel level) {
      AirfieldSites data = (AirfieldSites)level.getDataStorage().computeIfAbsent(AirfieldSites::load, AirfieldSites::new, "ivf_airfield");
      data.level = level;
      return data;
   }

   void put(AirfieldSites.Site site) {
      AirfieldSites.Site old = this.sites.get(site.pos().asLong());
      if (!site.equals(old)) {
         if (old != null || this.sites.size() < 4096) {
            this.sites.put(site.pos().asLong(), site);
            this.setDirty();
            AirfieldNetwork.changed(this.level, site);
         }
      }
   }

   void remove(BlockPos pos) {
      if (this.sites.remove(pos.asLong()) != null) {
         this.setDirty();
         AirfieldNetwork.removed(this.level, pos);
      }
   }

   public Collection<AirfieldSites.Site> all() {
      return Collections.unmodifiableCollection(this.sites.values());
   }

   public List<AirfieldSites.Site> near(double x, double z, double range, AirfieldSites.Kind... kinds) {
      EnumSet<AirfieldSites.Kind> wanted = EnumSet.copyOf(Arrays.asList(kinds));
      ArrayList<AirfieldSites.Site> out = new ArrayList<>();
      List<BlockPos> gone = null;

      for (AirfieldSites.Site s : this.sites.values()) {
         if (wanted.contains(s.kind()) && !(Math.hypot(s.x() - x, s.z() - z) > range)) {
            if (this.level != null && this.level.isLoaded(s.pos()) && !(this.level.getBlockState(s.pos()).getBlock() instanceof AirfieldBlocks)) {
               if (gone == null) {
                  gone = new ArrayList<>();
               }

               gone.add(s.pos());
            } else {
               out.add(s);
            }
         }
      }

      if (gone != null) {
         gone.forEach(this::remove);
      }

      return out;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (AirfieldSites.Site s : this.sites.values()) {
         CompoundTag t = new CompoundTag();
         t.putLong("p", s.pos().asLong());
         t.putByte("k", (byte)s.kind().ordinal());
         t.putFloat("c", s.course());
         t.putByte("s", (byte)s.setting());
         list.add(t);
      }

      tag.put("Sites", list);
      return tag;
   }

   private static AirfieldSites load(CompoundTag tag) {
      AirfieldSites data = new AirfieldSites();
      AirfieldSites.Kind[] kinds = AirfieldSites.Kind.values();

      for (Tag e : tag.getList("Sites", 10)) {
         CompoundTag t = (CompoundTag)e;
         int k = t.getByte("k");
         if (k >= 0 && k < kinds.length) {
            BlockPos pos = BlockPos.of(t.getLong("p"));
            data.sites.put(pos.asLong(), new AirfieldSites.Site(pos, kinds[k], t.getFloat("c"), Math.max(0, Math.min(3, t.getByte("s")))));
         }
      }

      return data;
   }

   public static enum Kind {
      PAPI,
      THRESHOLD,
      EDGE_LIGHT,
      THRESHOLD_LIGHT;
   }

   public static final class Known {
      public static final Map<Long, AirfieldSites.Site> SITES = new ConcurrentHashMap<>();
      public static volatile int revision;

      private Known() {
      }
   }

   public record Site(BlockPos pos, AirfieldSites.Kind kind, float course, int setting) {
      public double x() {
         return this.pos.getX() + 0.5;
      }

      public double z() {
         return this.pos.getZ() + 0.5;
      }
   }
}
