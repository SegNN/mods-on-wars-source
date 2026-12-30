package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.WeaponNetwork;
import java.util.Collection;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class SeatScreen extends Screen {
   public static final KeyMapping KEY = new SeatKeyMapping("key.ivf.seat_menu", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 71, "key.categories.ivf");
   private static final int ROW = 16;
   private static final int COLUMN = 150;
   private static final int GAP = 4;
   private static final int PAD = 8;
   private static final int MAX_ROWS = 14;
   private final Entity vehicle;
   static final int MIN_SEATS = 10;

   SeatScreen(Entity vehicle) {
      super(Component.translatable("screen.ivf.seats.title"));
      this.vehicle = vehicle;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         while (KEY.consumeClick()) {
            if (mc.screen == null && mc.player != null && offered(mc.player.getVehicle())) {
               mc.setScreen(new SeatScreen(mc.player.getVehicle()));
            }
         }
      }
   }

   static boolean offered(Entity vehicle) {
      return seats(vehicle) >= 10;
   }

   static int seats(Entity vehicle) {
      return vehicle instanceof HumveeEntity h ? h.variant().seats().size() : (vehicle instanceof Bmp2Entity b ? b.spec().seats().size() : 0);
   }

   private static Component name(Entity vehicle, int seat) {
      String key = vehicle instanceof HumveeEntity h ? h.variant().seatKey(seat) : "seat.ivf.bmp2." + seat;
      return Component.translatableWithFallback(key, Component.translatable("screen.ivf.seats.numbered", new Object[]{seat + 1}).getString());
   }

   private Collection<Integer> taken() {
      return this.vehicle instanceof HumveeEntity h ? h.seatMap().values() : ((Bmp2Entity)this.vehicle).seatMap().values();
   }

   private int own() {
      LocalPlayer p = Minecraft.getInstance().player;
      return this.vehicle instanceof HumveeEntity h ? h.seat(p) : ((Bmp2Entity)this.vehicle).seat(p);
   }

   private int count() {
      return seats(this.vehicle);
   }

   private int columns() {
      return (this.count() + 14 - 1) / 14;
   }

   private int rows() {
      return Math.min(14, this.count());
   }

   private int panelWidth() {
      return this.columns() * 150 + (this.columns() - 1) * 4 + 16;
   }

   private int panelHeight() {
      return 22 + this.rows() * 16 + 14;
   }

   private int left() {
      return (this.width - this.panelWidth()) / 2;
   }

   private int top() {
      return (this.height - this.panelHeight()) / 2;
   }

   private int at(double mouseX, double mouseY) {
      for (int i = 0; i < this.count(); i++) {
         int x = this.left() + 8 + i / 14 * 154;
         int y = this.top() + 22 + i % 14 * 16;
         if (mouseX >= x && mouseX < x + 150 && mouseY >= y && mouseY < y + 16 - 2) {
            return i;
         }
      }

      return -1;
   }

   int[] center(int seat) {
      return new int[]{this.left() + 8 + seat / 14 * 154 + 75, this.top() + 22 + seat % 14 * 16 + 8 - 1};
   }

   private void choose(int seat) {
      if (seat >= 0 && seat < this.count()) {
         if (seat != this.own()) {
            WeaponNetwork.CHANNEL.sendToServer(new WeaponNetwork.SeatSelect(this.vehicle.getId(), seat));
         }

         this.onClose();
      }
   }

   public void tick() {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p == null || p.getVehicle() != this.vehicle) {
         this.onClose();
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      int left = this.left();
      int top = this.top();
      int hover = this.at(mouseX, mouseY);
      int own = this.own();
      Collection<Integer> taken = this.taken();
      DashboardStyle.plate(g, left, top, this.panelWidth(), this.panelHeight(), 4, true);
      DashboardStyle.inBox(g, this.title, left + 8, top + 5, this.panelWidth() - 16, 12, -1776412, 1, true);

      for (int i = 0; i < this.count(); i++) {
         int x = left + 8 + i / 14 * 154;
         int y = top + 22 + i % 14 * 16;
         boolean mine = i == own;
         boolean busy = !mine && taken.contains(i);
         int edge = mine ? -1776412 : (i == hover && !busy ? -9803158 : -11908534);
         DashboardStyle.plate(g, x, y, 150, 14, 2, edge, i == hover && !busy ? -12698050 : -14277082, -13619152, -14803426, false);
         String label = (i < 9 ? i + 1 + ". " : "") + name(this.vehicle, i).getString();
         if (busy) {
            label = label + " — " + Component.translatable("screen.ivf.seats.taken").getString();
         }

         IvfUi.text(g, this.font, IvfUi.fit(this.font, label, 142, 0.75F), x + 4, y + 4, busy ? -7368817 : (mine ? -8529089 : -1776412), 0.75F);
      }

      IvfUi.text(g, this.font, Component.translatable("screen.ivf.seats.footer").getString(), left + 8, top + this.panelHeight() - 11, -7368817, 0.75F);
      super.render(g, mouseX, mouseY, partial);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int seat = this.at(mouseX, mouseY);
      if (button != 0 || seat < 0 || seat != this.own() && this.taken().contains(seat)) {
         return super.mouseClicked(mouseX, mouseY, button);
      } else {
         this.choose(seat);
         return true;
      }
   }

   public boolean keyPressed(int key, int scan, int modifiers) {
      if (KEY.matches(key, scan)) {
         this.onClose();
         return true;
      } else {
         int number = key - 49;
         if (number >= 0 && number < 9 && number < this.count() && !this.taken().contains(number)) {
            this.choose(number);
            return true;
         } else {
            return super.keyPressed(key, scan, modifiers);
         }
      }
   }

   public boolean isPauseScreen() {
      return false;
   }
}
