package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.block.FLPVBlocks;
import com.flpv.block.MainTentBlock;
import com.flpv.block.StructureCollisionBlock;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.atmo.FLPVShaders;
import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.gui.FLPVRadialMenuScreen;
import com.flpv.client.gui.FLPVVehicleResupplyScreen;
import com.flpv.client.gui.economy.FLPVFactoryClient;
import com.flpv.client.gui.menu.FLPVControlsScreen;
import com.flpv.client.gui.menu.FLPVLoadingScreenRenderer;
import com.flpv.client.gui.menu.FLPVMenuButton;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.reforger.ReforgerInventoryScreen;
import com.flpv.client.gunpose.GunPoses;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.BodyCardHud;
import com.flpv.client.hud.CockpitHud;
import com.flpv.client.hud.DecorHintsHud;
import com.flpv.client.hud.FLPVAdminTagsClient;
import com.flpv.client.hud.FLPVAreaHud;
import com.flpv.client.hud.FLPVHandsHud;
import com.flpv.client.hud.FLPVHealthBarRenderer;
import com.flpv.client.hud.FLPVHitMarkerRenderer;
import com.flpv.client.hud.FLPVHudPrefs;
import com.flpv.client.hud.FLPVNpcPlateHud;
import com.flpv.client.hud.FLPVOreNodesClient;
import com.flpv.client.hud.FLPVPlayerCardHud;
import com.flpv.client.hud.FLPVReviveHudRenderer;
import com.flpv.client.hud.FLPVScoreboardRenderer;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.hud.FLPVUgonkaClient;
import com.flpv.client.hud.FLPVVehicleFlipHud;
import com.flpv.client.hud.FLPVVehicleHintsHud;
import com.flpv.client.hud.ModernHudRenderer;
import com.flpv.client.hud.VoicePlates;
import com.flpv.client.interaction.FLPVIncomingInteractionClient;
import com.flpv.client.kpz.FLPVExecutionClient;
import com.flpv.client.map.FLPVVehicleMapManager;
import com.flpv.client.org.OrgTags;
import com.flpv.client.render.FLPVAirstrikeTrackWorldRenderer;
import com.flpv.client.render.FLPVColorGradingManager;
import com.flpv.client.render.StructureHitboxDebugRenderer;
import com.flpv.client.screenshot.ImageTransferable;
import com.flpv.client.sound.FLPVAirstrikeSoundClientHelper;
import com.flpv.client.ui.FLPVChatLayout;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVFrameUi;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVRankIcons;
import com.flpv.client.ui.FLPVUi;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.compat.FLPVTaczMovementCompat;
import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.compat.VehicleStatus;
import com.flpv.compat.voicechat.FLPVVoicechatPlugin;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVSquadMember;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.StructureCollisionWorld;
import com.flpv.data.SupplyPoint;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVTerminalEntity;
import com.flpv.item.MedicalItem;
import com.flpv.ivf.IvfFleet;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.knock.FLPVKnockState;
import com.flpv.medical.FLPVMedicalDebuffs;
import com.flpv.network.FLPVBuildCreativeDestroyPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.GiveUpRequestPacket;
import com.flpv.network.LeaderInfo;
import com.flpv.network.MortarActionPacket;
import com.flpv.network.OpenReforgerInventoryPacket;
import com.flpv.network.ReviveCompletePacket;
import com.flpv.network.ReviveStatePacket;
import com.flpv.network.TeamLeaderCandidatePacket;
import com.flpv.optics.OpticItem;
import com.flpv.particle.FLPVParticles;
import com.flpv.ragdoll.client.ClientRagdollPoses;
import com.flpv.ragdoll.client.InterpolatedPose;
import com.flpv.ragdoll.client.RagdollCamera;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.ragdoll.net.FLPVRagdollInteractPacket;
import com.flpv.server.FLPVLevels;
import com.flpv.server.combat.FLPVBackpackRules;
import com.flpv.util.FLPVUtils;
import com.flpv.weed.client.WeedHud;
import com.flpv.weed.client.WeedPotHint;
import com.fpsvo.client.menu.SvoHomeScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.input.ShootKey;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ScreenshotEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.Clone;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent.Chat;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.InputEvent.MouseButton;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.RenderFog;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVClientForgeEvents {
   private static final ResourceLocation HUD_BLOCK_FONT = new ResourceLocation("flpv", "blockblueprint");
   private static final Style HUD_BLOCK_STYLE = Style.EMPTY.withFont(HUD_BLOCK_FONT);
   private static final ResourceLocation HUD_TICKET_ICON = new ResourceLocation("flpv", "textures/gui/hud/ticket.png");
   private static final ResourceLocation HUD_FLAG_BLUE = new ResourceLocation("flpv", "textures/gui/hud/flag_blue.png");
   private static final ResourceLocation HUD_FLAG_RED = new ResourceLocation("flpv", "textures/gui/hud/flag_red.png");
   private static long squadDeathTimerEnd = 0L;
   private static int holdLmbTicks = 0;
   public static int reviveProgressTicks = 0;
   public static UUID revivingTargetUuid = null;
   public static String revivingTargetName = "";
   private static UUID lastSentRevivingUuid = null;
   private static boolean knockFxActive = false;
   private static long soundStartTime = 0L;
   private static boolean forceOpenSquadsMenu = false;
   private static int flpvDeadTicks;
   private static boolean flpvBuildTickErrorLogged = false;
   private static int hotbarShowTicks = 0;
   private static float hotbarAnimProgress = 0.0F;
   private static float prevHotbarAnimProgress = 0.0F;
   private static int lastSelectedSlot = -1;
   private static final ItemStack[] lastHotbarItems = new ItemStack[9];
   public static final double FLPV_STAMINA_MAX = 80.0;
   private static final double FLPV_STAMINA_RECOVER = 24.0;
   private static double flpvStamina = 80.0;
   private static int flpvStaminaRegenCd = 0;
   private static boolean flpvExhausted = false;
   private static int spawnPendingTicks = 0;
   private static float captureAnim = 0.0F;
   private static float scoreHudAnim = 1.0F;
   private static float prepHudAnim = 0.0F;
   private static float recruitmentAlpha = 0.0F;
   private static float celebrationAlpha = 0.0F;
   private static float orderNotificationAlpha = 0.0F;
   private static final Map<Character, CapturePoint.Owner> PREV_OWNERS = new HashMap<>();
   private static final Map<String, CapturePoint.Owner> PREV_SUPPLY_OWNERS = new HashMap<>();
   private static long showCapturedMessageUntil = 0L;
   private static char lastCapturedLetter = 0;
   private static String lastCapturedSupplyPointName = null;
   private static CapturePoint.Owner lastCapturedOwner = null;
   private static boolean compassChecked = false;
   private static IGuiOverlay compassOverlayCached = null;
   private static int lastSeenRankIndex = -1;
   private static int rankUpBannerTicks = 0;
   private static String rankUpFrom = "";
   private static String rankUpTo = "";
   private static final RandomSource FLPV_SMOKE_RNG = RandomSource.create();
   private static boolean wasNearAmmoDepot = false;
   private static Field playerModelField;
   private static Field[] playerStringFields;
   private static long playerModelRetryAt;
   private static final ClassValue<Boolean> HIDES_NAME = new ClassValue<Boolean>() {
      protected Boolean computeValue(Class<?> var1) {
         String var2 = var1.getName();
         return var2.contains("Corpse") || var2.contains("Ragdoll");
      }
   };
   private static final ResourceLocation TEX_ELECTION_YES = new ResourceLocation("flpv", "textures/gui/election/yes.png");
   private static final ResourceLocation TEX_ELECTION_NO = new ResourceLocation("flpv", "textures/gui/election/no.png");
   private static Field overlayTextField;
   private static Field overlayTimeField;
   private static boolean overlayFieldsTried;
   private static Method FIRSTAID_RENDER_METHOD;
   private static boolean FIRSTAID_RENDER_LOOKED_UP;
   private static Method gunFromLocal;
   private static Method gunDataHolder;
   private static Method gunHolderReset;
   private static boolean gunOperatorChecked;
   private static float contextPromptAlpha = 0.0F;
   private static float maintenanceProgress = 0.0F;
   private static String contextKeyText = "";
   private static String contextActionText = "";
   private static int contextAccentColor = 3055870;
   private static double targetScreenX = 0.0;
   private static double targetScreenY = 0.0;
   private static boolean hasActiveContextTarget = false;
   private static boolean isMaintenanceTarget = false;
   private static boolean contextAnchorCrosshair = false;
   private static int draggedCorpse = -1;
   private static boolean flpvForceSprint;
   public static final int HUNGRY_FOOD = 3;
   private static double flpvLastParCoolStamina = -1.0;
   private static boolean mortarActionActive = false;
   private static FLPVClientForgeEvents.MortarActionType mortarActionType = FLPVClientForgeEvents.MortarActionType.DEPLOY;
   private static long mortarActionStartTime = 0L;
   private static Vec3 mortarStartPlayerPos = null;
   private static Vec3 mortarTargetPos = null;
   private static float mortarTargetYaw = 0.0F;
   private static UUID mortarTargetVehicleUuid = null;
   private static long mortarShiftRmbHoldStart = 0L;
   private static float mortarDeployProgress = 0.0F;
   private static long mortarDeployHoldStart = 0L;

   public static long getSquadDeathTimerEnd() {
      return squadDeathTimerEnd;
   }

   private FLPVClientForgeEvents() {
   }

   @SubscribeEvent
   public static void onItemTooltip(ItemTooltipEvent var0) {
      ItemStack var1 = var0.getItemStack();
      if (!MedicalItem.isKit(var1) && FLPVUtils.isHealingItem(var1)) {
         int var2 = var1.hasTag() && var1.getTag().contains("flpv_uses") ? var1.getTag().getInt("flpv_uses") : 0;
         if (var2 >= 1) {
            var0.getToolTip().add(Component.literal("§e✦ Зарядов: 1/2"));
         } else {
            var0.getToolTip().add(Component.literal("§7✦ Зарядов: 2/2"));
         }
      }

      int var7 = "fracturepoint".equals(var1.getItem().getCreatorModId(var1)) && FLPVBackpackRules.isBackpack(var1) ? FLPVBackpackRules.size(var1) : 0;
      if (var7 > 0) {
         var0.getToolTip()
            .add(
               Component.literal(
                  var7 == 1
                     ? "§7Малый: внутрь 1 оружие"
                     : (var7 == 2 ? "§7Средний: внутрь 2 оружия, +1 труба и +10 бинтов" : "§7Большой: внутрь 3 оружия, +2 трубы и +20 бинтов")
               )
            );
      }

      if (FLPVVehicleKeys.isKey(var1)) {
         CompoundTag var3 = var1.getTag();
         String var4 = var3 == null ? "" : var3.getString("flpvVehicleName");
         String var5 = var3 == null ? "" : var3.getString("keyUUID");
         List var6 = var0.getToolTip();
         if (!var4.isBlank()) {
            var6.add(Component.literal("§6Привязан к технике: §f" + var4));
            if (!var5.isBlank()) {
               var6.add(Component.literal("§8Ключ " + var5.substring(0, Math.min(4, var5.length())).toUpperCase(Locale.ROOT)));
            }

            var6.add(Component.literal("§7ПКМ по технике — открыть / закрыть"));
         } else {
            var6.add(Component.literal("§7Пустой ключ: ПКМ по своей технике — привязать"));
         }
      }
   }

   @SubscribeEvent
   public static void onGunShoot(GunShootEvent var0) {
      if (var0.getLogicalSide().isClient()) {
         LivingEntity var1 = var0.getShooter();
         if (var1 != null && var1.level().isClientSide()) {
            Level var2 = var1.level();
            double var3 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(var1.getEyePosition());
            if (!(var3 > 2304.0)) {
               Vec3 var5 = var1.getLookAngle();
               Vec3 var6 = var5.cross(new Vec3(0.0, 1.0, 0.0));
               var6 = var6.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : var6.normalize();
               Vec3 var7 = var6.cross(var5).normalize();
               Vec3 var8 = GunPoses.muzzle(var1);
               if (var8 == null) {
                  var8 = var1.getEyePosition().add(var5.scale(1.05)).add(0.0, -0.08, 0.0);
               }

               int var9 = var3 > 256.0 ? 2 : 5 + FLPV_SMOKE_RNG.nextInt(2);

               for (int var10 = 0; var10 < var9; var10++) {
                  double var11 = FLPV_SMOKE_RNG.nextDouble() * Math.PI * 2.0;
                  double var13 = 0.03 + FLPV_SMOKE_RNG.nextDouble() * 0.035;
                  Vec3 var15 = var6.scale(Math.cos(var11)).add(var7.scale(Math.sin(var11)));
                  double var16 = var15.x * var13 + var5.x * 0.015;
                  double var18 = var15.y * var13 + var5.y * 0.015;
                  double var20 = var15.z * var13 + var5.z * 0.015;
                  var2.addParticle(
                     (ParticleOptions)FLPVParticles.BULLET_SMOKE.get(),
                     var8.x + var15.x * 0.05,
                     var8.y + var15.y * 0.05,
                     var8.z + var15.z * 0.05,
                     var16,
                     var18,
                     var20
                  );
               }
            }
         }
      }
   }

   public static boolean isCorpseOrRagdoll(Entity var0) {
      if (var0 == null) {
         return false;
      } else if (var0 instanceof RagdollEntity var2) {
         return var2.isCorpse() || !var2.isKnockedLiving();
      } else {
         String var1 = var0.getClass().getName();
         return var1.contains("CorpseEntity") || var1.contains("corpse") || var1.contains("Corpse");
      }
   }

   public static Entity findTargetCorpse(Minecraft var0, float var1, double var2) {
      if (var0.player != null && var0.level != null) {
         Vec3 var4 = var0.player.getEyePosition(var1);
         Vec3 var5 = var0.player.getViewVector(var1).normalize();
         BlockHitResult var6 = var0.level.clip(new ClipContext(var4, var4.add(var5.scale(var2)), Block.COLLIDER, Fluid.NONE, var0.player));
         double var7 = var2;
         if (var6.getType() == Type.BLOCK) {
            var7 = Math.min(var2, var4.distanceTo(var6.getLocation()));
         }

         if (var7 < 0.2) {
            return null;
         } else {
            Vec3 var9 = var4.add(var5.scale(var7));
            AABB var10 = var0.player.getBoundingBox().inflate(var7 + 0.5);
            Object var11 = null;
            double var12 = Double.MAX_VALUE;

            label59:
            for (Entity var15 : var0.level.getEntities(var0.player, var10, FLPVClientForgeEvents::isCorpseOrRagdoll)) {
               AABB var16 = var15.getBoundingBox().inflate(0.25);
               if (var16.clip(var4, var9).isPresent()) {
                  double var26 = var4.distanceToSqr(var15.position());
                  if (var26 < var12) {
                     var12 = var26;
                     var11 = var15;
                  }
               } else if (var15 instanceof RagdollEntity var17) {
                  InterpolatedPose var18 = ClientRagdollPoses.get(var17.getId());
                  if (var18 != null) {
                     boolean var19 = false;

                     for (int var20 = 0; var20 < 6; var20++) {
                        Vec3 var21 = var18.position(var1, var20);
                        Vec3 var22 = var21.subtract(var4);
                        double var23 = var22.dot(var5);
                        if (var23 >= 0.1 && var23 <= var7) {
                           Vec3 var25 = var4.add(var5.scale(var23));
                           if (var25.distanceToSqr(var21) <= 0.16) {
                              var19 = true;
                              if (var19) {
                                 double var27 = var4.distanceToSqr(var17.position());
                                 if (var27 < var12) {
                                    var12 = var27;
                                    var11 = var17;
                                 }
                              }
                              continue label59;
                           }
                        }
                     }
                     break;
                  }
               }
            }

            return (Entity)var11;
         }
      } else {
         return null;
      }
   }

   public static void triggerLootCorpse(Minecraft var0, Entity var1) {
      if (var0.player != null && var1 != null) {
         if (var1 instanceof RagdollEntity var2) {
            FLPVNetwork.CHANNEL.sendToServer(new FLPVRagdollInteractPacket(var2.getId(), FLPVRagdollInteractPacket.Action.LOOT_CORPSE));
         } else {
            var0.gameMode.interact(var0.player, var1, InteractionHand.MAIN_HAND);
         }
      }
   }

   @SubscribeEvent
   public static void onRagdollRightClick(Pre var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && FLPVKnockState.isKnocked(var1.player.getUUID())) {
         var0.setCanceled(true);
      } else {
         if (var0.getButton() == 1 && var0.getAction() == 1 && var1.player != null && var1.level != null && var1.screen == null) {
            Entity var2 = isHoldingGun(var1.player) ? null : findTargetCorpse(var1, 1.0F, 3.0);
            if (var2 != null) {
               triggerLootCorpse(var1, var2);
               var0.setCanceled(true);
               return;
            }

            Player var3 = findTargetPlayer(var1, 16.0);
            if (var3 != null) {
               showPlayerTargetInfo(var3);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEntityInteract(EntityInteract var0) {
      if (var0.getLevel().isClientSide && var0.getTarget() instanceof Player var1) {
         showPlayerTargetInfo(var1);
      }
   }

   public static void showPlayerTargetInfo(Player var0) {
      if (var0 != null && !FLPVDownedBodyGuard.isDowned(var0.getId())) {
         FLPVPlayerCardHud.showFor(var0);
      }
   }

   private static Player findTargetPlayer(Minecraft var0, double var1) {
      if (var0.player != null && var0.level != null) {
         if (var0.crosshairPickEntity instanceof Player var3 && var3 != var0.player) {
            return var3;
         } else if (var0.hitResult instanceof EntityHitResult var10 && var10.getEntity() instanceof Player var12 && var12 != var0.player) {
            return var12;
         } else {
            Vec3 var11 = var0.player.getEyePosition(1.0F);
            Vec3 var13 = var0.player.getViewVector(1.0F);
            Vec3 var15 = var11.add(var13.scale(var1));
            AABB var6 = var0.player.getBoundingBox().expandTowards(var13.scale(var1)).inflate(1.0);
            EntityHitResult var7 = ProjectileUtil.getEntityHitResult(
               var0.level, var0.player, var11, var15, var6, var1x -> var1x instanceof Player && var1x != var0.player
            );
            return var7 != null && var7.getEntity() instanceof Player var8 ? var8 : null;
         }
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void onBuildMovement(MovementInputUpdateEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player == null || !FLPVKnockState.isKnocked(var1.player.getUUID()) && RagdollCamera.ridden() == null) {
         if (FLPVBuildMode.active || FLPVVehicleSpawnMode.active) {
            Input var3 = var0.getInput();
            var3.up = false;
            var3.down = false;
            var3.left = false;
            var3.right = false;
            var3.jumping = false;
            var3.shiftKeyDown = false;
            var3.forwardImpulse = 0.0F;
            var3.leftImpulse = 0.0F;
         }
      } else {
         Input var2 = var0.getInput();
         var2.up = false;
         var2.down = false;
         var2.left = false;
         var2.right = false;
         var2.jumping = false;
         var2.shiftKeyDown = false;
         var2.forwardImpulse = 0.0F;
         var2.leftImpulse = 0.0F;
      }
   }

   @SubscribeEvent
   public static void onBuildHand(RenderHandEvent var0) {
      if (FLPVBuildMode.active) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBuildOverlayPre(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre var0) {
      if (FLPVBuildMode.active) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBuildFog(RenderFog var0) {
      if (FLPVBuildMode.active) {
         var0.setNearPlaneDistance(FLPVBuildMode.fogNear());
         var0.setFarPlaneDistance(FLPVBuildMode.fogFar());
         var0.setCanceled(true);
      } else if (FLPVVehicleSpawnMode.active) {
         var0.setNearPlaneDistance(FLPVVehicleSpawnMode.fogNear());
         var0.setFarPlaneDistance(FLPVVehicleSpawnMode.fogFar());
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBuildRenderLevel(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft var1 = Minecraft.getInstance();
         FLPVBuildMode.renderWorld(var0.getPoseStack(), var1.renderBuffers().bufferSource(), var0.getCamera().getPosition(), var0.getPartialTick(), var0.getFrustum());
         FLPVVehicleSpawnMode.renderWorld(var0.getPoseStack(), var1.renderBuffers().bufferSource(), var0.getCamera().getPosition(), var0.getFrustum());
         FLPVMaintenanceTerminalClient.renderWorld(var0.getPoseStack(), var1.renderBuffers().bufferSource(), var0.getCamera().getPosition());
         FLPVConstructionClient.renderWorld(var0.getPoseStack(), var1.renderBuffers().bufferSource(), var0.getCamera().getPosition());
         StructureHitboxDebugRenderer.render(var0.getPoseStack(), var1.renderBuffers().bufferSource(), var0.getCamera().getPosition());
      }
   }

   @SubscribeEvent
   public static void onBuildHud(Post var0) {
      if (FLPVBuildMode.active) {
         FLPVBuildMode.renderHud(var0.getGuiGraphics(), var0.getWindow().getGuiScaledWidth(), var0.getWindow().getGuiScaledHeight());
      } else if (FLPVVehicleSpawnMode.active) {
         FLPVVehicleSpawnMode.renderHud(var0.getGuiGraphics(), var0.getWindow().getGuiScaledWidth(), var0.getWindow().getGuiScaledHeight());
      }
   }

   @SubscribeEvent
   public static void onBuildScreenOpen(Opening var0) {
      if (FLPVBuildMode.active || FLPVVehicleSpawnMode.active) {
         if (var0.getScreen() instanceof DeathScreen) {
            FLPVBuildMode.exit();
            FLPVVehicleSpawnMode.exit();
            return;
         }

         if (var0.getScreen() instanceof PauseScreen) {
            FLPVBuildMode.exit();
            FLPVVehicleSpawnMode.exit();
            var0.setCanceled(true);
            return;
         }

         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBuildInteract(InteractionKeyMappingTriggered var0) {
      if (FLPVVehicleSpawnMode.active) {
         if (var0.isAttack()) {
            FLPVVehicleSpawnMode.requestSpawn();
         }

         var0.setSwingHand(false);
         var0.setCanceled(true);
      } else if (!FLPVBuildMode.active) {
         if (var0.isAttack() && tryCreativeDestroyStructure()) {
            var0.setSwingHand(false);
            var0.setCanceled(true);
         }
      } else {
         if (var0.isAttack()) {
            FLPVBuildMode.placeSelected();
         }

         var0.setSwingHand(false);
         var0.setCanceled(true);
      }
   }

   private static boolean tryCreativeDestroyStructure() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null && var0.level != null && var0.gameMode != null && var0.screen == null && var0.player.isCreative()) {
         Vec3 var1 = var0.player.getEyePosition(1.0F);
         Vec3 var2 = var1.add(var0.player.getViewVector(1.0F).scale(var0.gameMode.getPickRange()));
         StructureCollisionWorld.StructureHit var3 = StructureCollisionWorld.raycastMovement(var0.level, var1, var2);
         if (var3 == null) {
            return false;
         } else {
            HitResult var4 = var0.hitResult;
            if (var4 != null && var4.getType() != Type.MISS && var1.distanceToSqr(var4.getLocation()) <= var1.distanceToSqr(var3.location()) + 1.0E-6) {
               return false;
            } else {
               FLPVNetwork.CHANNEL.sendToServer(new FLPVBuildCreativeDestroyPacket(var3.structureId()));
               var0.player.swing(InteractionHand.MAIN_HAND);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onBuildScroll(MouseScrollingEvent var0) {
      if (FLPVBuildMode.active) {
         FLPVBuildMode.scroll(var0.getScrollDelta());
         var0.setCanceled(true);
      } else if (FLPVVehicleSpawnMode.active) {
         FLPVVehicleSpawnMode.scroll(var0.getScrollDelta());
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onScreenMouseScrollPre(net.minecraftforge.client.event.ScreenEvent.MouseScrolled.Pre var0) {
      if (var0.getScreen() instanceof ChatScreen var1) {
         double var14 = var0.getMouseX();
         double var4 = var0.getMouseY();
         int var6 = var1.height;
         byte var7 = 8;
         short var8 = 236;
         int var9 = FLPVChatLayout.getHeaderY(var6);
         int var10 = FLPVChatLayout.chatBottomY(var6);
         if (var14 >= var7 && var14 <= var7 + var8 && var4 >= var9 && var4 <= var10) {
            double var11 = var0.getScrollDelta();
            if (var11 != 0.0) {
               int var13 = (int)Math.signum(var11) * (Screen.hasShiftDown() ? 7 : 3);
               Minecraft.getInstance().gui.getChat().scrollChat(var13);
               var0.setCanceled(true);
            }
         }
      }
   }

   private static void tickVehicleResupplyDepot(Minecraft var0) {
      if (var0.player != null && var0.level != null && !var0.player.isSpectator()) {
         EntityVehicleF_Physics var1 = FLPVVehicleResupplyCompat.getPlayerVehicle(var0.player);
         if (var1 != null && !var1.outOfHealth) {
            boolean var2 = false;

            for (FLPVClientData.PlacedStructure var4 : FLPVClientData.placedStructures()) {
               if (var4.structureOrdinal() == FLPVStructures.AMMO.ordinal() && var4.complete()) {
                  double var5 = var1.position.x - var4.x();
                  double var7 = var1.position.y - var4.y();
                  double var9 = var1.position.z - var4.z();
                  if (var5 * var5 + var7 * var7 + var9 * var9 <= 225.0) {
                     var2 = true;
                     break;
                  }
               }
            }

            if (var2) {
               if (!wasNearAmmoDepot && var0.screen == null) {
                  VehicleStatus var11 = FLPVVehicleResupplyCompat.getStatus(var1);
                  if (var11 != null) {
                     var0.setScreen(new FLPVVehicleResupplyScreen(var11));
                  }
               }

               wasNearAmmoDepot = true;
            } else {
               wasNearAmmoDepot = false;
            }
         } else {
            wasNearAmmoDepot = false;
         }
      } else {
         wasNearAmmoDepot = false;
      }
   }

   public static boolean thirdPersonAllowed(Minecraft var0) {
      if (var0.player == null) {
         return true;
      } else if (var0.player.hasPermissions(2) || var0.player.getPermissionLevel() >= 2) {
         return true;
      } else if (FLPVClientData.media) {
         return true;
      } else {
         return FLPVExecutionClient.cinematic()
            ? true
            : var0.player.getVehicle() != null && !(var0.player.getVehicle() instanceof Player) || ridingIvfVehicle(var0);
      }
   }

   @SubscribeEvent
   public static void onClientTickStart(ClientTickEvent var0) {
      if (var0.phase == Phase.START) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && !thirdPersonAllowed(var1)) {
            for (KeyMapping var5 : var1.options.keyMappings) {
               if ("key.ivf.view".equals(var5.getName())) {
                  while (var5.consumeClick()) {
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (FLPVBuildMode.active && (var1.player == null || var1.level == null || !var1.player.isAlive())) {
            FLPVBuildMode.exit();
         }

         if (FLPVVehicleSpawnMode.active && (var1.player == null || var1.level == null || !var1.player.isAlive())) {
            FLPVVehicleSpawnMode.exit();
         }

         if (var1.player != null && var1.level != null) {
            boolean var2 = var1.player.hasPermissions(2) || var1.player.getPermissionLevel() >= 2;
            if (!var2) {
               if (!thirdPersonAllowed(var1) && var1.options.getCameraType() != CameraType.FIRST_PERSON) {
                  var1.options.setCameraType(CameraType.FIRST_PERSON);
               }

               if (var1.options.hideGui && !FLPVClientData.media) {
                  var1.options.hideGui = false;
               }

               if (var1.getEntityRenderDispatcher().shouldRenderHitBoxes()) {
                  var1.getEntityRenderDispatcher().setRenderHitBoxes(false);
               }
            }

            flpvTickStamina(var1.player);
            FLPVConcussionFX.clientTick();
            FLPVColorGradingManager.tickClient(var1);
            FLPVTaczMovementCompat.onClientTick();
            FLPVVehicleMapManager.clientTick();
            if (FLPVClientData.xpReasonTimer > 0) {
               FLPVClientData.xpReasonTimer--;
            }

            if (FLPVClientData.orderNotificationTimer > 0) {
               FLPVClientData.orderNotificationTimer--;
            }

            tickRankUpBanner();

            try {
               FLPVBuildMode.clientTick();
            } catch (Throwable var16) {
               try {
                  FLPVBuildMode.exit();
               } catch (Throwable var15) {
               }

               if (!flpvBuildTickErrorLogged) {
                  flpvBuildTickErrorLogged = true;
                  LogManager.getLogger("flpv").error("Build-mode tick failed; disabling build mode this session", var16);
               }
            }

            try {
               FLPVVehicleSpawnMode.clientTick();
            } catch (Throwable var14) {
               FLPVVehicleSpawnMode.exit();
            }

            tickVehicleResupplyDepot(var1);
            tickMortarAction(var1);
            if (var1.screen instanceof DeathScreen) {
               FLPVClientData.awaitingDeployAfterDeath = true;
               var1.player.respawn();
               forceOpenSquadsMenu = false;
               var1.setScreen(null);
            }

            if (!var1.player.isAlive() && !(var1.screen instanceof DeathScreen)) {
               if (++flpvDeadTicks > 40) {
                  flpvDeadTicks = 0;
                  FLPVClientData.awaitingDeployAfterDeath = true;
                  var1.player.respawn();
               }
            } else {
               flpvDeadTicks = 0;
            }

            if (!var1.player.isAlive()) {
               FLPVClientData.awaitingDeployAfterDeath = true;
               FLPVClientData.setPlayerKnocked(var1.player.getUUID(), false, 0L);
            }

            forceOpenSquadsMenu = false;
            if (FLPVClientData.isKnocked(var1.player.getUUID())) {
               var1.player.getInventory().selected = 0;

               try {
                  ShootKey.SHOOT_KEY.setDown(false);
               } catch (Throwable var13) {
               }

               resetGunOperator(var1.player);
               if (!knockFxActive) {
                  knockFxActive = true;
                  soundStartTime = System.currentTimeMillis();
               }

               boolean var3 = GLFW.glfwGetMouseButton(var1.getWindow().getWindow(), 0) == 1;
               if (var3) {
                  holdLmbTicks++;
                  if (holdLmbTicks % 5 == 0 || holdLmbTicks >= 200) {
                     FLPVNetwork.CHANNEL.sendToServer(new GiveUpRequestPacket(true));
                  }
               } else if (holdLmbTicks > 0) {
                  holdLmbTicks = 0;
                  FLPVNetwork.CHANNEL.sendToServer(new GiveUpRequestPacket(false));
               }
            } else {
               holdLmbTicks = 0;
               knockFxActive = false;
            }

            if (!FLPVClientData.isKnocked(var1.player.getUUID())) {
               Entity var20 = var1.crosshairPickEntity;
               boolean var4 = GLFW.glfwGetMouseButton(var1.getWindow().getWindow(), 1) == 1;
               boolean var5 = var1.player.getMainHandItem().isEmpty();
               UUID var6 = null;
               String var7 = "";
               if (var20 instanceof Player var8) {
                  UUID var9 = var8.getUUID();
                  if (FLPVClientData.isKnocked(var9)) {
                     boolean var10 = false;
                     if (var9.equals(var1.player.getUUID())) {
                        var10 = true;
                     } else {
                        for (LeaderInfo var12 : FLPVClientData.teammates()) {
                           if (var12.uuid().equals(var9)) {
                              var10 = true;
                              break;
                           }
                        }
                     }

                     double var33 = var1.player.distanceToSqr(var8);
                     if (var10 && var33 <= 9.0 && var5 && var4) {
                        var6 = var9;
                        var7 = var8.getGameProfile().getName();
                     }
                  }
               }

               if (var6 != null) {
                  if (revivingTargetUuid == null || !revivingTargetUuid.equals(var6)) {
                     revivingTargetUuid = var6;
                     revivingTargetName = var7;
                     reviveProgressTicks = 0;
                     var1.player
                        .sendSystemMessage(Component.literal(FLPVAdminTagsClient.admin() ? "§7Вы поднимаете игрока " + var7 + "..." : "§7Вы поднимаете союзника..."));
                  }

                  reviveProgressTicks++;
                  if (reviveProgressTicks >= 200) {
                     FLPVNetwork.CHANNEL.sendToServer(new ReviveCompletePacket(var6));
                     revivingTargetUuid = null;
                     reviveProgressTicks = 0;
                  }
               } else if (reviveProgressTicks > 0) {
                  reviveProgressTicks = Math.max(0, reviveProgressTicks - 2);
                  if (reviveProgressTicks == 0) {
                     revivingTargetUuid = null;
                  }
               } else {
                  revivingTargetUuid = null;
               }
            } else {
               reviveProgressTicks = 0;
               revivingTargetUuid = null;
            }

            if (!Objects.equals(revivingTargetUuid, lastSentRevivingUuid)) {
               if (lastSentRevivingUuid != null) {
                  FLPVNetwork.CHANNEL.sendToServer(new ReviveStatePacket(lastSentRevivingUuid, false));
               }

               if (revivingTargetUuid != null) {
                  FLPVNetwork.CHANNEL.sendToServer(new ReviveStatePacket(revivingTargetUuid, true));
               }

               lastSentRevivingUuid = revivingTargetUuid;
            }

            if (var1.gameMode != null) {
               GameType var21 = var1.gameMode.getPlayerMode();
               boolean var25 = var21 == GameType.SURVIVAL || var21 == GameType.ADVENTURE;
               if (!var25 || !var1.player.isAlive()) {
                  squadDeathTimerEnd = 0L;
               } else if (!FLPVClientData.squad().hasSquad()) {
                  if (squadDeathTimerEnd == 0L) {
                     squadDeathTimerEnd = System.currentTimeMillis() + 60000L;
                  }
               } else {
                  squadDeathTimerEnd = 0L;
               }
            }

            if (!FLPVClientData.authenticated) {
               if (!(var1.screen instanceof FLPVAuthScreen)) {
                  var1.setScreen(new FLPVAuthScreen());
               }

               return;
            }

            if (FLPVClientData.getGameState() == 3) {
               if (!(var1.screen instanceof FLPVMatchEndScreen)) {
                  var1.setScreen(new FLPVMatchEndScreen());
               }

               return;
            }
         }

         FLPVKeyMappings.handleTick();
         if (var1.player != null && var1.level != null) {
            if (var1.gameMode != null) {
               GameType var17 = var1.gameMode.getPlayerMode();
               boolean var22 = var17 == GameType.SURVIVAL || var17 == GameType.ADVENTURE;
               if (var22) {
                  if (FLPVClientData.isSpawnPending()) {
                     FLPVClientData.setSpawnPending(false);
                     spawnPendingTicks = 0;
                     if (var1.screen instanceof FLPVMainMenuScreen) {
                        var1.setScreen(null);
                     }
                  }
               } else if (FLPVClientData.isSpawnPending()) {
                  spawnPendingTicks++;
                  if (spawnPendingTicks > 100) {
                     FLPVClientData.setSpawnPending(false);
                     spawnPendingTicks = 0;
                  }
               } else {
                  spawnPendingTicks = 0;
               }
            }

            for (Player var23 : var1.level.players()) {
               if (var23 instanceof AbstractClientPlayer var26) {
                  forceDefaultModel(var26);
               }
            }

            boolean var19 = false;
            int var24 = var1.player.getInventory().selected;
            if (lastSelectedSlot == -1) {
               lastSelectedSlot = var24;
               var19 = true;
            } else if (var24 != lastSelectedSlot) {
               lastSelectedSlot = var24;
               var19 = true;
            }

            for (int var27 = 0; var27 < 9; var27++) {
               ItemStack var29 = var1.player.getInventory().getItem(var27);
               if (lastHotbarItems[var27] == null) {
                  lastHotbarItems[var27] = var29.copy();
               } else {
                  ItemStack var31 = lastHotbarItems[var27];
                  if (var29.getItem() != var31.getItem() || var29.getCount() != var31.getCount()) {
                     var19 = true;
                     lastHotbarItems[var27] = var29.copy();
                  }
               }
            }

            if (var19) {
               hotbarShowTicks = 60;
            }

            prevHotbarAnimProgress = hotbarAnimProgress;
            if (IvfCockpit.takesHotbar()) {
               hotbarShowTicks = 0;
               prevHotbarAnimProgress = 0.0F;
               hotbarAnimProgress = 0.0F;
            } else if (hotbarShowTicks > 0) {
               hotbarShowTicks--;
               if (hotbarAnimProgress < 1.0F) {
                  hotbarAnimProgress = Math.min(1.0F, hotbarAnimProgress + 0.1F);
               }
            } else if (hotbarAnimProgress > 0.0F) {
               hotbarAnimProgress = Math.max(0.0F, hotbarAnimProgress - 0.05F);
            }

            FLPVAirstrikeFx.clientTick();
            FLPVClientData.tickAirstrikes();
            FLPVAirstrikeSoundClientHelper.clientTick();
            if (var1.player != null && !var1.player.hasPermissions(2) && FLPVUtils.isRidingIVVehicle(var1.player)) {
               ItemStack var28 = var1.player.getMainHandItem();
               if (FLPVUtils.isTaczGunItem(var28)) {
                  for (int var30 = 0; var30 < 9; var30++) {
                     ItemStack var32 = var1.player.getInventory().getItem(var30);
                     if (var32.isEmpty() || !FLPVUtils.isTaczGunItem(var32)) {
                        var1.player.getInventory().selected = var30;
                        break;
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onClientPlayerClone(Clone var0) {
      FLPVBuildMode.exit();
      FLPVVehicleSpawnMode.exit();
      FLPVMaintenanceTerminalClient.reset();
      FLPVConstructionClient.reset();
   }

   @SubscribeEvent
   public static void onClientLogin(LoggingIn var0) {
      FLPVRadioClient.reset();
      FLPVClientData.media = false;
      FLPVRadioClient.sendConfig();
   }

   @SubscribeEvent
   public static void onClientLogout(LoggingOut var0) {
      FLPVRadioClient.reset();
      FLPVBuildMode.exit();
      FLPVAirstrikeSoundClientHelper.stopAll();
      FLPVVehicleSpawnMode.exit();
      FLPVMaintenanceTerminalClient.reset();
      FLPVConstructionClient.reset();
      StructureHitboxDebugRenderer.setEnabled(false);
      FLPVClientData.clearPlacedStructures();
      FLPVClientData.resetTeamSession();
      knockFxActive = false;
   }

   @SubscribeEvent
   public static void onRenderPlayerPre(net.minecraftforge.client.event.RenderPlayerEvent.Pre var0) {
      if (var0.getEntity() instanceof AbstractClientPlayer var2) {
         forceDefaultModel(var2);
      }
   }

   private static void forceDefaultModel(AbstractClientPlayer var0) {
      try {
         PlayerInfo var1 = getPlayerInfoReflectively(var0);
         if (var1 == null) {
            return;
         }

         Field var2 = playerModelField;
         if (var2 == null) {
            long var3 = System.currentTimeMillis();
            if (var3 < playerModelRetryAt) {
               return;
            }

            if (playerStringFields == null) {
               ArrayList<Field> var5 = new ArrayList<>();

               for (Field var9 : PlayerInfo.class.getDeclaredFields()) {
                  if (var9.getType() == String.class) {
                     var9.setAccessible(true);
                     var5.add(var9);
                  }
               }

               playerStringFields = var5.toArray(new Field[0]);
            }

            for (Field var17 : playerStringFields) {
               if (var17.getName().equals("model") || var17.getName().equals("f_105297_")) {
                  var2 = var17;
                  break;
               }
            }

            if (var2 == null) {
               for (Field var18 : playerStringFields) {
                  Object var19 = var18.get(var1);
                  if ("slim".equals(var19) || "default".equals(var19)) {
                     var2 = var18;
                     break;
                  }
               }
            }

            if (var2 == null) {
               playerModelRetryAt = var3 + 5000L;
               return;
            }

            playerModelField = var2;
         }

         if (!"default".equals(var2.get(var1))) {
            var2.set(var1, "default");
         }
      } catch (Exception var10) {
      }
   }

   private static FLPVTeam getPlayerTeam(UUID var0) {
      return FLPVClientData.sideOfUniform(FLPVClientData.getUniform(var0));
   }

   private static String getTeammateNickname(Player var0) {
      UUID var1 = var0.getUUID();

      for (LeaderInfo var3 : FLPVClientData.teammates()) {
         if (var3.uuid().equals(var1)) {
            return var3.name();
         }
      }

      for (LeaderInfo var7 : FLPVClientData.squadLeaders()) {
         if (var7.uuid().equals(var1)) {
            return var7.name();
         }
      }

      if (FLPVClientData.squad() != null && FLPVClientData.squad().members() != null) {
         String var6 = var0.getGameProfile().getName();

         for (FLPVSquadMember var4 : FLPVClientData.squad().members()) {
            if (var4.name().equalsIgnoreCase(var6)) {
               return var4.name();
            }
         }
      }

      return var0.getGameProfile().getName();
   }

   private static void renderCustomTeammateName(Player var0, RenderNameTagEvent var1) {
      Minecraft var2 = Minecraft.getInstance();
      Font var3 = var2.font;
      PoseStack var4 = var1.getPoseStack();
      MultiBufferSource var5 = var1.getMultiBufferSource();
      int var6 = var1.getPackedLight();
      float var7 = var0.getNameTagOffsetY();
      var4.pushPose();
      var4.translate(0.0F, var7, 0.0F);
      Quaternionf var8 = var2.getEntityRenderDispatcher().cameraOrientation();
      var4.mulPose(var8);
      double var9 = Math.sqrt(var2.getEntityRenderDispatcher().distanceToSqr(var0));
      float var11 = 0.008F + 0.0295F * (float)Math.min(1.0, Math.max(0.0, (var9 - 2.0) / 28.0));
      var4.scale(-var11, -var11, var11);
      Matrix4f var12 = var4.last().pose();
      String var13 = getTeammateNickname(var0);
      MutableComponent var14 = Component.literal(var13);
      float var15 = -var3.width(var14) / 2;
      var3.drawInBatch(var14, var15, 0.0F, -1, false, var12, var5, DisplayMode.SEE_THROUGH, 0, var6);
      float var16 = FLPVVoicechatPlugin.getTalkingAlpha(var0.getUUID());
      if (var16 > 0.05F) {
         String var17 = " \ud83d\udd0a";
         MutableComponent var18 = Component.literal(var17);
         int var19 = (int)(var16 * 255.0F);
         int var20 = var19 << 24 | 2278750;
         var3.drawInBatch(var18, var15 + var3.width(var14), 0.0F, var20, false, var12, var5, DisplayMode.SEE_THROUGH, 0, var6);
      }

      var4.popPose();
   }

   @SubscribeEvent
   public static void onRenderNameTag(RenderNameTagEvent var0) {
      if (hidesName(var0.getEntity())) {
         var0.setResult(Result.DENY);
      }
   }

   public static boolean hidesName(Entity var0) {
      if (var0 instanceof Player) {
         return true;
      } else {
         return var0 instanceof RagdollEntity ? true : HIDES_NAME.get(var0.getClass());
      }
   }

   @SubscribeEvent
   public static void onScreenOpening(Opening var0) {
      if (var0.getNewScreen() != null && var0.getNewScreen().getClass() == TitleScreen.class && !Boolean.getBoolean("flpv.vanillaTitle")) {
         var0.setNewScreen(new SvoHomeScreen());
      } else if (var0.getNewScreen() != null && var0.getNewScreen().getClass().getName().contains("CuriosScreen")) {
         var0.setCanceled(true);
      } else {
         if (var0.getNewScreen() instanceof InventoryScreen) {
            Minecraft var1 = Minecraft.getInstance();
            if (var1.player != null && !var1.player.isSpectator() && !var1.player.isCreative()) {
               var0.setCanceled(true);
               Entity var2 = findNearestCorpse(var1, 2.0);
               int var3 = var2 != null ? var2.getId() : -1;
               FLPVNetwork.sendToServerSafe(new OpenReforgerInventoryPacket(var3));
               return;
            }
         }

         if (ClientAccessGuard.isBlocked(var0.getNewScreen())) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onPauseInit(net.minecraftforge.client.event.ScreenEvent.Init.Post var0) {
      if (var0.getScreen() instanceof PauseScreen var1) {
         Minecraft var7 = Minecraft.getInstance();
         if (var7.player != null && var7.level != null) {
            int var3 = var1.height - 28;
            var0.addListener(FLPVMenuButton.action(10, var3, 190, "Обращение в администрацию", () -> {
               var7.setScreen(null);
               var7.player.connection.sendCommand("report");
            }));
            if (var7.player.hasPermissions(2)) {
               var3 -= 24;
               var0.addListener(FLPVMenuButton.action(10, var3, 190, "Админпанель", () -> {
                  var7.setScreen(null);
                  var7.player.connection.sendCommand("adminpanel");
               }));
            }

            int var4 = var3 - 24;
            FLPVMenuButton var5 = FLPVMenuButton.value(10, var4 - 24, 190, "Улучшение картинки", FLPVClientForgeEvents::qualityValue, FLPVShaders::cycleQuality);
            var5.active = !FLPVShaders.packMode();
            FLPVMenuButton var6 = FLPVMenuButton.toggle(10, var4, 190, "Шейдеры FP", FLPVShaderPack::on, () -> {
               FLPVShaders.toggle();
               var5.active = !FLPVShaders.packMode();
            });
            var6.active = FLPVShaderPack.oculusLoaded();
            if (!var6.active) {
               var6.setTooltip(Tooltip.create(Component.literal("Нужен Oculus")));
            }

            var0.addListener(var6);
            var0.addListener(var5);
            var0.addListener(FLPVMenuButton.action(10, var4 - 120, 190, "Настройки игры", () -> var7.setScreen(new FLPVControlsScreen(var1))));
            var0.addListener(FLPVMenuButton.toggle(10, var4 - 72, 190, "Плашка захвата", FLPVHudPrefs::capturePlate, FLPVHudPrefs::toggleCapturePlate));
            var0.addListener(FLPVMenuButton.toggle(10, var4 - 96, 190, "Таймер вайпа", FLPVHudPrefs::wipeBar, FLPVHudPrefs::toggleWipeBar));
            if (IvfHitPanelSwitch.available()) {
               var0.addListener(FLPVMenuButton.toggle(10, var4 - 48, 190, "Панель попаданий", IvfHitPanelSwitch::visible, IvfHitPanelSwitch::toggle));
            }
         }
      }
   }

   private static String qualityValue() {
      String var0 = FLPVShaders.qualityName();
      return var0.isEmpty() ? var0 : var0.charAt(0) + var0.substring(1).toLowerCase(Locale.ROOT);
   }

   private static IGuiOverlay getCompassOverlay() {
      if (!compassChecked) {
         compassChecked = true;

         try {
            Class var0 = Class.forName("com.nelti.compassfl.CompassOverlay");
            Field var1 = var0.getField("HUD_COMPASS");
            compassOverlayCached = (IGuiOverlay)var1.get(null);
         } catch (Exception var2) {
         }
      }

      return compassOverlayCached;
   }

   private static int getTeamPlayerCount(Minecraft var0, boolean var1) {
      if (var0.getConnection() == null) {
         return 0;
      } else {
         int var2 = 0;
         Collection<PlayerInfo> var3 = var0.getConnection().getOnlinePlayers();
         Scoreboard var4 = var0.level != null ? var0.level.getScoreboard() : null;
         if (var4 == null) {
            return 0;
         } else {
            for (PlayerInfo var6 : var3) {
               PlayerTeam var7 = var4.getPlayersTeam(var6.getProfile().getName());
               if (var7 != null) {
                  String var8 = var7.getName();
                  if (var1) {
                     if (var8.equals("02_flpv_r") || var8.equals("00_flpva_r")) {
                        var2++;
                     }
                  } else if (var8.equals("01_flpv_b") || var8.equals("00_flpva_b")) {
                     var2++;
                  }
               }
            }

            return var2;
         }
      }
   }

   private static String getStageName(int var0) {
      switch (var0) {
         case 0:
         case 3:
         default:
            return "NONE";
         case 1:
            return "INTERMISSION";
         case 2:
            return "BATTLE";
      }
   }

   private static Component hudText(String var0) {
      return Component.literal(var0).withStyle(HUD_BLOCK_STYLE);
   }

   private static int hudTextWidth(Font var0, String var1) {
      return var0.width(hudText(var1));
   }

   private static void drawHudText(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, boolean var6) {
      var0.drawString(var1, hudText(var2), var3, var4, var5, var6);
   }

   private static void drawScaledHudText(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, boolean var6, float var7) {
      PoseStack var8 = var0.pose();
      var8.pushPose();
      var8.translate(var3, var4, 0.0F);
      var8.scale(var7, var7, 1.0F);
      drawHudText(var0, var1, var2, 0, 0, var5, var6);
      var8.popPose();
   }

   private static void tickRankUpBanner() {
      int var0 = FLPVLevels.getRankIndex(FLPVClientData.clientRankXp);
      if (lastSeenRankIndex < 0) {
         lastSeenRankIndex = var0;
      } else if (var0 <= lastSeenRankIndex
         || FLPVClientData.lastXpGainAmount <= 0
         || Minecraft.getInstance().player != null && OrgTags.isPmc(Minecraft.getInstance().player.getUUID())) {
         if (var0 != lastSeenRankIndex) {
            lastSeenRankIndex = var0;
         }
      } else {
         rankUpFrom = rankNameUpper(lastSeenRankIndex);
         rankUpTo = rankNameUpper(var0);
         rankUpBannerTicks = 120;
         lastSeenRankIndex = var0;
      }

      if (rankUpBannerTicks > 0) {
         rankUpBannerTicks--;
      }
   }

   private static String rankNameUpper(int var0) {
      return FLPVLevels.getRankNameForIndex(var0).toUpperCase(Locale.ROOT);
   }

   private static void drawRankUpBanner(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (var0.screen == null && rankUpBannerTicks > 0) {
         float var5 = Math.max(0.0F, rankUpBannerTicks - var4);
         float var6 = Mth.clamp((120.0F - var5) / 14.0F, 0.0F, 1.0F);
         float var7 = Mth.clamp(var5 / 14.0F, 0.0F, 1.0F);
         float var8 = Math.min(var6, var7);
         if (!(var8 <= 0.001F)) {
            float var9 = 1.0F - (float)Math.pow(1.0F - var8, 3.0);
            short var11 = 200;
            byte var12 = 54;
            int var13 = var2 - var11 - 16;
            int var14 = var2 + 24;
            int var15 = (int)(var14 + (var13 - var14) * var9);
            byte var16 = 100;
            int var17 = (int)(var8 * 255.0F);
            int var18 = var17 << 24 | 16777215;
            int var19 = var17 << 24 | 3055870;
            var1.fill(var15, var16, var15 + var11, var16 + var12, (int)(242.0F * var8) << 24 | 854794);
            FLPVUi.outline(var1, var15, var16, var11, var12, (int)(136.0F * var8) << 24 | 3355443);
            var1.fill(var15, var16, var15 + 3, var16 + var12, (int)(255.0F * var8) << 24 | 3055870);
            byte var20 = 38;
            int var21 = var15 + 10;
            int var22 = var16 + (var12 - var20) / 2;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var8);
            var1.blit(FLPVRankIcons.forRankIndex(lastSeenRankIndex), var21, var22, var20, var20, 0.0F, 0.0F, 128, 128, 128, 128);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            FLPVFont var23 = FLPVFont.getNoAA(9.5F);
            FLPVFont var24 = FLPVFont.getNoAA(12.0F);
            float var25 = var15 + 54;
            var23.draw(var1.pose(), "ВАШЕ ЗВАНИЕ ПОВЫШЕНО!", var25, var16 + 10, var18);
            var24.draw(var1.pose(), rankUpTo, var25, var16 + 26, var19);
         }
      }
   }

   private static void drawModernTopHud(Minecraft var0, GuiGraphics var1, int var2, int var3, int var4) {
      Font var5 = var0.font;
      ResourceLocation var6 = new ResourceLocation("flpv", "minecraft_ten_two");
      Style var7 = Style.EMPTY.withFont(var6).withBold(false);
      int var8 = var5.width(Component.literal("00:00").withStyle(var7));
      int var9 = var2 - 84;
      int var10 = var2 + 48;
      byte var11 = 36;
      byte var12 = 36;
      byte var13 = 11;
      byte var14 = 11;
      int var15 = var3 + 6;
      int var16 = var3 + 19;
      int var17 = var9 + var11 / 2;
      int var18 = var10 + var11 / 2;
      int var19 = var17 - var13 / 2;
      int var20 = var18 - var13 / 2;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.4F);
      var1.blit(HUD_FLAG_BLUE, var9 + 2, var3 - 6 + 2, var11, var12, 0.0F, 0.0F, 128, 128, 128, 128);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var1.blit(HUD_FLAG_BLUE, var9, var3 - 6, var11, var12, 0.0F, 0.0F, 128, 128, 128, 128);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.4F);
      var1.blit(HUD_FLAG_RED, var10 + 2, var3 - 6 + 2, var11, var12, 0.0F, 0.0F, 128, 128, 128, 128);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var1.blit(HUD_FLAG_RED, var10, var3 - 6, var11, var12, 0.0F, 0.0F, 128, 128, 128, 128);
      if (FLPVClientData.teamLeaderElectionActive && System.currentTimeMillis() < FLPVClientData.teamLeaderElectionEndMillis) {
         long var21 = Math.max(0L, (FLPVClientData.teamLeaderElectionEndMillis - System.currentTimeMillis()) / 1000L);
         String var23 = String.format("ДО ВЫБОРА ЛИДЕРА %d:%02d", var21 / 60L, var21 % 60L);
         MutableComponent var24 = Component.literal(var23).withStyle(var7);
         int var25 = var5.width(var24);
         var1.drawString(var5, var24, var2 - var25 / 2, var16 + 12, -13312, true);
      }
   }

   private static void drawMatchCountdown(Minecraft var0, GuiGraphics var1, int var2, int var3) {
      long var4 = FLPVClientData.getTimerEndMillis();
      long var6 = System.currentTimeMillis();
      long var8 = var4 - var6;
      int var10 = FLPVClientData.getDisplayGameState();
      if (var10 == 1 && var8 > 0L && var8 <= 5000L) {
         long var29 = var8 / 1000L + 1L;
         long var30 = var8 % 1000L;
         float var32 = (float)var30 / 1000.0F;
         float var33 = (float)Math.sin((1.0F - var32) * Math.PI);
         var33 = Math.max(0.2F, Math.min(1.0F, var33 * 1.3F));
         float var35 = 4.2F + var32 * 0.6F;
         String var36 = String.valueOf(var29);
         ResourceLocation var37 = new ResourceLocation("flpv", "minecraft_ten_two");
         Style var38 = Style.EMPTY.withFont(var37).withBold(false);
         MutableComponent var39 = Component.literal(var36).withStyle(var38);
         Font var40 = var0.font;
         int var41 = var40.width(var39);
         int var42 = (int)(var33 * 255.0F) << 24 | 2278750;
         PoseStack var43 = var1.pose();
         var43.pushPose();
         float var44 = var2 / 2.0F;
         float var27 = var3 / 2.0F - 20.0F;
         var43.translate(var44, var27, 0.0F);
         var43.scale(var35, var35, 1.0F);
         var43.translate(-var41 / 2.0F, -9 / 2.0F, 0.0F);
         int var28 = (int)(var33 * 160.0F) << 24;
         var1.drawString(var40, var39, 1, 1, var28, false);
         var1.drawString(var40, var39, 0, 0, var42, false);
         var43.popPose();
      } else if (var10 == 2 && FLPVClientData.baseOpenedAtMillis > 0L) {
         long var11 = var6 - FLPVClientData.baseOpenedAtMillis;
         if (var11 >= 0L && var11 <= 3800L) {
            float var13 = 1.0F;
            float var14 = 0.0F;
            if (var11 < 400L) {
               float var15 = (float)var11 / 400.0F;
               var13 = var15;
               var14 = 1.0F - var15;
            } else if (var11 > 2400L) {
               var13 = Math.max(0.0F, (float)(3800L - var11) / 1400.0F);
            }

            if (var13 > 0.02F) {
               String var31 = "БАЗЫ ОТКРЫТЫ";
               ResourceLocation var16 = new ResourceLocation("flpv", "minecraft_ten_two");
               Style var17 = Style.EMPTY.withFont(var16).withBold(false);
               MutableComponent var18 = Component.literal(var31).withStyle(var17);
               Font var19 = var0.font;
               int var20 = var19.width(var18);
               int var21 = (int)(var13 * 255.0F) << 24 | 2278750;
               int var22 = (int)(var13 * 180.0F) << 24;
               PoseStack var23 = var1.pose();
               var23.pushPose();
               float var24 = var2 / 2.0F;
               float var25 = var3 / 2.0F - 16.0F;
               float var26 = 2.8F + var14 * 0.6F;
               var23.translate(var24, var25, 0.0F);
               var23.scale(var26, var26, 1.0F);
               var23.translate(-var20 / 2.0F, -9 / 2.0F, 0.0F);
               var1.drawString(var19, var18, 1, 1, var22, false);
               var1.drawString(var19, var18, -1, -1, var22, false);
               var1.drawString(var19, var18, 0, 0, var21, false);
               var23.popPose();
            }
         }
      }
   }

   private static void drawOurHUD(Minecraft var0, GuiGraphics var1, int var2, float var3) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableDepthTest();
      RenderSystem.disableScissor();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      int var4 = var2 / 2;
      int var5 = FLPVClientData.getDisplayGameState();
      float var6 = 1.0F;
      float var7 = 0.0F;
      if (Math.abs(scoreHudAnim - var6) > 0.001F) {
         scoreHudAnim = scoreHudAnim + (var6 - scoreHudAnim) * 0.1F;
      } else {
         scoreHudAnim = var6;
      }

      if (Math.abs(prepHudAnim - var7) > 0.001F) {
         prepHudAnim = prepHudAnim + (var7 - prepHudAnim) * 0.1F;
      } else {
         prepHudAnim = var7;
      }

      int var8 = (int)(6.0F - 40.0F * (1.0F - scoreHudAnim));
      boolean var9 = var0.options.keyPlayerList.isDown();
      if (scoreHudAnim > 0.0F && !var9) {
         drawModernTopHud(var0, var1, var4, var8, var5);
      }

      PoseStack var10 = var1.pose();
      var10.pushPose();
      double var11 = var0.getWindow().getGuiScale();
      float var13 = 1.0F;
      if (var11 > 0.0) {
         int var14 = var0.getWindow().getHeight();
         float var15 = 2.0F / (float)var11 * (var14 / 1080.0F);
         float var16 = var15 * (float)var11;
         float var17 = Math.max(1.0F, (float)Math.round(var16));
         var13 = var17 / (float)var11;
      }

      var10.translate(var4, 0.0F, 0.0F);
      var10.scale(var13, var13, 1.0F);
      var10.translate(-var4, 0.0F, 0.0F);
      byte var58 = 78;
      byte var59 = 17;
      byte var60 = 42;
      int var61 = var4 - var60 - var58;
      int var18 = var4 + var60;
      byte var19 = 6;
      float var20 = Math.max(scoreHudAnim, prepHudAnim);
      if (var20 > 0.0F && var0.player != null && (var0.player.hasPermissions(2) || var0.player.isCreative())) {
         int var21 = (int)(12.0F - 40.0F * (1.0F - var20));
         byte var22 = 72;
         byte var23 = 26;
         int var24 = var4 + 131;
         FLPVUi.drawRoundedRect(var1, var24, var21, var22, var23, -804779508);
         FLPVUi.drawRoundedOutline(var1, var24, var21, var22, var23, 872415231);
         var1.fill(var24 + 1, var21 + 2, var24 + 3, var21 + var23 - 2, -13721346);
         double var25 = FLPVClientData.getTps();
         double var27 = FLPVClientData.getMspt();
         FLPVFont var29 = FLPVFont.getNoAA(8.5F);
         int var30 = var25 >= 18.0 ? -14498466 : (var25 >= 15.0 ? -1395960 : -1096636);
         var29.draw(var1.pose(), "TPS", var24 + 7, var21 + 3.5F, -7699842);
         var29.draw(var1.pose(), String.format(Locale.US, "%.2f", var25), var24 + 30, var21 + 3.5F, var30);
         int var31 = var27 <= 35.0 ? -13058568 : (var27 <= 50.0 ? -1395960 : -1096636);
         var29.draw(var1.pose(), "MSPT", var24 + 7, var21 + 14.0F, -7699842);
         var29.draw(var1.pose(), String.format(Locale.US, "%.1f", var27), var24 + 36, var21 + 14.0F, var31);
      }

      char var62 = 0;
      String var63 = null;
      CapturePoint.Owner var64 = null;

      for (CapturePoint var68 : FLPVClientData.points()) {
         char var26 = var68.letter();
         CapturePoint.Owner var76 = PREV_OWNERS.get(var26);
         if (var76 != null && var76 != var68.owner() && var68.owner() != CapturePoint.Owner.NEUTRAL) {
            var62 = var26;
            var64 = var68.owner();
         }

         PREV_OWNERS.put(var26, var68.owner());
      }

      for (SupplyPoint var69 : FLPVClientData.supplyPoints()) {
         String var72 = var69.name() != null && !var69.name().isBlank() ? var69.name() : "SP_" + var69.letter();
         CapturePoint.Owner var77 = PREV_SUPPLY_OWNERS.get(var72);
         if (var77 != null && var77 != var69.owner() && var69.owner() != CapturePoint.Owner.NEUTRAL) {
            var63 = var69.name() != null && !var69.name().isBlank() ? var69.name() : "ПУНКТ СНАБЖЕНИЯ " + var69.letter();
            var64 = var69.owner();
         }

         PREV_SUPPLY_OWNERS.put(var72, var69.owner());
      }

      if (var64 != null) {
         showCapturedMessageUntil = System.currentTimeMillis() + 3000L;
         lastCapturedLetter = var62;
         lastCapturedSupplyPointName = var63;
         lastCapturedOwner = var64;
      }

      CapturePoint var67 = null;

      for (CapturePoint var73 : FLPVClientData.points()) {
         if (var73.capturing()) {
            var67 = var73;
            break;
         }
      }

      SupplyPoint var71 = null;
      if (var67 == null && var0.player != null) {
         double var74 = var0.player.getX();
         double var28 = var0.player.getZ();

         for (SupplyPoint var87 : FLPVClientData.supplyPoints()) {
            double var32 = var74 - var87.x();
            double var34 = var28 - var87.z();
            double var36 = Math.max(8.0, var87.radius());
            if (var32 * var32 + var34 * var34 <= var36 * var36) {
               var71 = var87;
               break;
            }
         }
      }

      boolean var75 = System.currentTimeMillis() < showCapturedMessageUntil;
      float var78 = var67 == null && var71 == null && !var75 ? 0.0F : 1.0F;
      if (Math.abs(captureAnim - var78) > 0.001F) {
         captureAnim = captureAnim + (var78 - captureAnim) * 0.1F;
      } else {
         captureAnim = var78;
      }

      if (scoreHudAnim > 0.0F && captureAnim > 0.0F && !var9) {
         int var79 = var8 + 58;
         byte var82 = 34;
         int var84 = var79 - (int)((1.0F - captureAnim) * var82);
         short var88 = 220;
         int var91 = var4 - var88 / 2;
         int var33 = (int)(255.0F * captureAnim);
         int var96 = var33 << 24 | 723208;
         int var35 = var33 << 24 | 4011054;
         int var100 = var33 << 24 | -13721346;
         var1.fill(var91, var84, var91 + var88, var84 + var82, var96);
         FLPVUi.outline(var1, var91, var84, var88, var82, var35);
         var1.fill(var91, var84, var91 + var88, var84 + 2, var100);
         FLPVFont var37 = FLPVFont.getNoAA(8.0F);
         int var38 = (int)(captureAnim * 255.0F) << 24;
         if (var75) {
            FLPVTeam var39 = FLPVClientData.localTeam();
            FLPVTeam var40 = FLPVTeam.NONE;
            if (lastCapturedOwner == CapturePoint.Owner.RED) {
               var40 = FLPVTeam.RED;
            } else if (lastCapturedOwner == CapturePoint.Owner.BLUE) {
               var40 = FLPVTeam.BLUE;
            }

            String var41 = lastCapturedSupplyPointName != null ? lastCapturedSupplyPointName : "ТОЧКУ: " + Character.toUpperCase(lastCapturedLetter);
            String var42;
            int var43;
            if (var39 == FLPVTeam.NONE) {
               var42 = "ЗАХВАЧЕНО: " + var41;
               var43 = lastCapturedOwner == CapturePoint.Owner.NEUTRAL ? 16777215 : lastCapturedOwner.color() & 16777215;
            } else if (var40 == var39) {
               var42 = "ВЫ ЗАХВАТИЛИ " + var41;
               var43 = 5635925;
            } else {
               var42 = "ВРАГ ЗАХВАТИЛ " + var41;
               var43 = 16733525;
            }

            int var44 = var38 | var43;
            int var45 = (int)var37.getWidth(var42);
            int var46 = var4 - var45 / 2;
            int var47 = var84 + (var82 - var37.getLineHeight()) / 2 + 1;
            var37.draw(var1.pose(), var42, var46, var47, var44);
         } else if (var67 != null) {
            int var104 = Math.min(100, Math.max(0, Math.round(var67.progress() / 100.0F * 100.0F)));
            FLPVTeam var110 = FLPVClientData.localTeam();
            FLPVTeam var113 = FLPVTeam.NONE;
            if (var67.capturingTeam() == CapturePoint.Owner.RED) {
               var113 = FLPVTeam.RED;
            } else if (var67.capturingTeam() == CapturePoint.Owner.BLUE) {
               var113 = FLPVTeam.BLUE;
            }

            boolean var116 = var113 == var110 && var110 != FLPVTeam.NONE;
            boolean var120 = !var116 && var110 != FLPVTeam.NONE;
            int var124;
            if (var120) {
               var124 = 15680580;
            } else {
               var124 = var67.capturingTeam() == CapturePoint.Owner.NEUTRAL ? 16777215 : var67.capturingTeam().color() & 16777215;
            }

            int var126 = var38 | var124;
            String var107;
            if (var110 == FLPVTeam.NONE) {
               if (var67.owner() == CapturePoint.Owner.NEUTRAL) {
                  var107 = "ЗАХВАТ ТОЧКИ " + Character.toUpperCase(var67.letter()) + ": " + var104 + "%";
               } else {
                  var107 = "НЕЙТРАЛИЗАЦИЯ ТОЧКИ " + Character.toUpperCase(var67.letter()) + ": " + var104 + "%";
               }
            } else if (var116) {
               if (var67.owner() == CapturePoint.Owner.NEUTRAL) {
                  var107 = "ВЫ ЗАХВАТЫВАЕТЕ ТОЧКУ " + Character.toUpperCase(var67.letter()) + ": " + var104 + "%";
               } else {
                  var107 = "ВЫ НЕЙТРАЛИЗУЕТЕ ТОЧКУ " + Character.toUpperCase(var67.letter()) + ": " + var104 + "%";
               }
            } else if (var67.owner() == CapturePoint.Owner.NEUTRAL) {
               var107 = "ВРАГ ЗАХВАТЫВАЕТ ТОЧКУ " + Character.toUpperCase(var67.letter()) + ": " + var104 + "%";
            } else {
               var107 = "ВРАГ НЕЙТРАЛИЗУЕТ ТОЧКУ " + Character.toUpperCase(var67.letter()) + ": " + var104 + "%";
            }

            int var129 = (int)var37.getWidth(var107);
            int var48 = var4 - var129 / 2;
            int var49 = var84 + 6;
            var37.draw(var1.pose(), var107, var48, var49, var126);
            int var50 = var91 + 10;
            int var51 = var84 + 18;
            int var52 = var88 - 20;
            byte var53 = 8;
            int var54 = (int)(var67.progress() / 100.0F * var52);
            int var55 = var38 & 0xFF000000 | 328965;
            int var56 = var38 & 0xFF000000 | 2038552;
            var1.fill(var50, var51, var50 + var52, var51 + var53, var55);
            FLPVUi.outline(var1, var50, var51, var52, var53, var56);
            if (var54 > 0) {
               int var57 = var38 & 0xFF000000 | (var120 ? 15680580 : 3055870);
               var1.fill(var50 + 1, var51 + 1, var50 + Math.min(var52 - 1, var54), var51 + var53 - 1, var57);
            }
         } else if (var71 != null) {
            FLPVTeam var105 = FLPVClientData.localTeam();
            boolean var108 = var71.capturing() || var71.progress() > 0;
            String var111 = var71.name() != null && !var71.name().isBlank() ? var71.name().toUpperCase(Locale.ROOT) : "ПУНКТ СНАБЖЕНИЯ " + var71.letter();
            int var117 = 16777215;
            float var121 = 0.0F;
            boolean var125 = false;
            String var114;
            if (var108) {
               FLPVTeam var127 = FLPVTeam.NONE;
               if (var71.capturingTeam() == CapturePoint.Owner.RED) {
                  var127 = FLPVTeam.RED;
               } else if (var71.capturingTeam() == CapturePoint.Owner.BLUE) {
                  var127 = FLPVTeam.BLUE;
               }

               boolean var130 = var127 == var105 && var105 != FLPVTeam.NONE;
               var125 = !var130 && var105 != FLPVTeam.NONE;
               boolean var132 = var71.owner() != CapturePoint.Owner.NEUTRAL;
               String var134 = var132 ? "НЕЙТРАЛИЗУЕТ " : "ЗАХВАТЫВАЕТ ";
               String var136 = var132 ? "НЕЙТРАЛИЗУЕТЕ " : "ЗАХВАТЫВАЕТЕ ";
               String var138 = var132 ? "НЕЙТРАЛИЗАЦИЯ " : "ЗАХВАТ ";
               if (var125) {
                  var117 = 15680580;
                  var114 = "ВРАГ " + var134 + var111 + ": " + var71.progress() + "%";
               } else if (var130) {
                  var117 = 2278750;
                  var114 = "ВЫ " + var136 + var111 + ": " + var71.progress() + "%";
               } else {
                  var117 = 3055870;
                  var114 = var138 + var111 + ": " + var71.progress() + "%";
               }

               var121 = var71.progress() / 100.0F;
            } else {
               var114 = var111 + " | САПЛАЙ: " + var71.supply() + " / " + var71.maxSupply();
               var121 = Math.max(0.0F, Math.min(1.0F, (float)var71.supply() / Math.max(1, var71.maxSupply())));
               var117 = var71.owner() == CapturePoint.Owner.RED ? 15680580 : (var71.owner() == CapturePoint.Owner.BLUE ? 3718648 : 14729360);
            }

            int var128 = var38 | var117;
            int var131 = (int)var37.getWidth(var114);
            int var133 = var4 - var131 / 2;
            int var135 = var84 + 6;
            var37.draw(var1.pose(), var114, var133, var135, var128);
            int var137 = var91 + 10;
            int var139 = var84 + 18;
            int var140 = var88 - 20;
            byte var141 = 8;
            int var142 = (int)(var121 * var140);
            int var143 = var38 & 0xFF000000 | 328965;
            int var144 = var38 & 0xFF000000 | 2038552;
            var1.fill(var137, var139, var137 + var140, var139 + var141, var143);
            FLPVUi.outline(var1, var137, var139, var140, var141, var144);
            if (var142 > 0) {
               int var145 = var38 & 0xFF000000 | (var125 ? 15680580 : 3055870);
               var1.fill(var137 + 1, var139 + 1, var137 + Math.min(var140 - 1, var142), var139 + var141 - 1, var145);
            }
         }
      }

      if (squadDeathTimerEnd > 0L) {
         long var80 = (squadDeathTimerEnd - System.currentTimeMillis()) / 1000L;
         if (var80 >= 0L) {
            float var85 = (float)(System.currentTimeMillis() % 1000L) / 1000.0F;
            float var89 = (float)Math.sin(var85 * Math.PI * 2.0);
            float var92 = 0.5F + 0.5F * var89;
            int var94 = (int)(100.0F + 155.0F * var92);
            int var97 = var94 << 24 | 16724787;
            short var99 = 160;
            byte var101 = 34;
            int var102 = var4 - var99 / 2;
            int var103 = 50 + (int)(40.0F * scoreHudAnim);
            var1.fill(var102 - 1, var103 - 1, var102 + var99 + 1, var103 + var101 + 1, 855638016);
            var1.fill(var102, var103, var102 + var99, var103 + var101, -1440739312);
            FLPVUi.outline(var1, var102, var103, var99, var101, var97);
            String var106 = "ВСТУПИТЕ В ОТРЯД!";
            String var109 = String.format("СМЕРТЬ ЧЕРЕЗ %d СЕК", var80);
            int var112 = -52429;
            byte var115 = -1;
            int var119 = var0.font.width(var106);
            int var123 = var0.font.width(var109);
            FLPVUi.text(var1, var0.font, var106, var4 - var119 / 2, var103 + 4, var112);
            FLPVUi.text(var1, var0.font, var109, var4 - var123 / 2, var103 + 18, var115);
         }
      }

      var10.popPose();
      long var81 = FLPVKeyMappings.getPingCooldownEndTime() - System.currentTimeMillis();
      if (var81 > 0L) {
         int var86 = var0.getWindow().getGuiScaledHeight();
         String var90 = "у вас перезарядка меток: " + String.format(Locale.US, "%.1f", var81 / 1000.0) + "с";
         int var93 = var0.font.width(var90);
         int var95 = var4 - var93 / 2;
         int var98 = var86 - 48;
         var1.drawString(var0.font, var90, var95, var98, 1722460842, true);
      }

      if (var0.player != null && FLPVClientData.isKnocked(var0.player.getUUID())) {
         drawKnockdownOverlay(var0, var1, var2);
      }

      if (revivingTargetUuid != null && reviveProgressTicks > 0) {
         drawReviveProgressOverlay(var0, var1, var2);
      }

      drawTeamLeaderRecruitmentNotification(var0, var1, var2);
      drawTeamLeaderCelebrationBanner(var0, var1, var2);
      drawLeaderOrderNotification(var0, var1, var2);
      RenderSystem.enableDepthTest();
   }

   private static void drawTeamLeaderRecruitmentNotification(Minecraft var0, GuiGraphics var1, int var2) {
      if (var0.screen == null) {
         boolean var3 = FLPVClientData.teamLeaderElectionActive
            && System.currentTimeMillis() < FLPVClientData.teamLeaderElectionEndMillis
            && !FLPVClientData.leaderDismissedThisIntermission;
         recruitmentAlpha = Mth.lerp(0.12F, recruitmentAlpha, var3 ? 1.0F : 0.0F);
         if (!(recruitmentAlpha <= 0.005F)) {
            float var4 = recruitmentAlpha;
            short var5 = 210;
            byte var6 = 80;
            int var7 = var2 - var5;
            int var8 = (int)(var7 + (var5 + 20) * (1.0F - var4));
            byte var9 = 46;
            int var10 = (int)(238.0F * var4);
            int var11 = (int)(255.0F * var4);
            int var12 = var10 << 24 | 789258;
            int var13 = var11 << 24 | 2761760;
            int var14 = var11 << 24 | 3055870;
            int var15 = var11 << 24 | 16777215;
            int var16 = var11 << 24 | 9077374;
            var1.fill(var8, var9, var8 + var5, var9 + var6, var12);
            FLPVUi.outline(var1, var8, var9, var5, var6, var13);
            var1.fill(var8, var9, var8 + 2, var9 + var6, var14);
            FLPVFont var17 = FLPVFont.getNoAA(9.5F);
            FLPVFont var18 = FLPVFont.getNoAA(8.0F);
            FLPVFont var19 = FLPVFont.getNoAA(8.5F);
            var17.drawCenteredWithShadow(var1.pose(), "ОТКРЫТ НАБОР НА НОВОГО ЛИДЕРА", var8 + var5 / 2.0F, var9 + 8, var15);
            var18.drawCenteredWithShadow(var1.pose(), "НАЖМИТЕ НА КНОПКУ 2 ЕСЛИ ВЫ ХОТИТЕ ПРИНЯТЬ", var8 + var5 / 2.0F, var9 + 22, var16);
            var18.drawCenteredWithShadow(var1.pose(), "УЧАСТИЕ, 3 ЕСЛИ ОТКАЗЫВАЕТЕСЬ", var8 + var5 / 2.0F, var9 + 32, var16);
            byte var20 = 16;
            int var21 = var8 + var5 / 4 + 8;
            int var22 = var9 + 44;
            var1.blit(TEX_ELECTION_YES, var21 - var20 / 2, var22, 0.0F, 0.0F, var20, var20, var20, var20);
            byte var23 = 56;
            byte var24 = 14;
            int var25 = var9 + 61;
            int var26 = var21 - var23 / 2;
            var1.fill(var26, var25, var26 + var23, var25 + var24, (int)(204.0F * var4) << 24 | 1971214);
            FLPVUi.outline(var1, var26, var25, var23, var24, var14);
            float var27 = var25 + (var24 - var19.getLineHeight()) / 2.0F;
            var19.drawCenteredWithShadow(var1.pose(), "2 ЗА", var26 + var23 / 2.0F, var27, var14);
            int var28 = var8 + 3 * var5 / 4 - 8;
            var1.blit(TEX_ELECTION_NO, var28 - var20 / 2, var22, 0.0F, 0.0F, var20, var20, var20, var20);
            int var29 = var28 - var23 / 2;
            var1.fill(var29, var25, var29 + var23, var25 + var24, (int)(204.0F * var4) << 24 | 1971214);
            FLPVUi.outline(var1, var29, var25, var23, var24, var14);
            float var30 = var25 + (var24 - var19.getLineHeight()) / 2.0F;
            var19.drawCenteredWithShadow(var1.pose(), "3 ПРОТИВ", var29 + var23 / 2.0F, var30, var14);
         }
      }
   }

   private static void drawTeamLeaderCelebrationBanner(Minecraft var0, GuiGraphics var1, int var2) {
      if (var0.screen == null) {
         long var3 = FLPVClientData.leaderAssignedCelebrationUntil - System.currentTimeMillis();
         boolean var5 = var3 > 0L;
         celebrationAlpha = Mth.lerp(0.08F, celebrationAlpha, var5 ? 1.0F : 0.0F);
         if (!(celebrationAlpha <= 0.01F)) {
            float var6 = celebrationAlpha;
            int var7 = var0.getWindow().getGuiScaledHeight();
            short var8 = 520;
            byte var9 = 58;
            int var10 = (var2 - var8) / 2;
            int var11 = (var7 - var9) / 2 - 40;
            int var12 = var11 - (int)(15.0F * (1.0F - var6));
            int var13 = (int)(240.0F * var6);
            int var14 = (int)(255.0F * var6);
            int var15 = (int)(255.0F * var6);
            int var16 = (int)(255.0F * var6);
            int var17 = var13 << 24 | 527370;
            int var18 = var14 << 24 | 1096065;
            int var19 = var15 << 24 | 1096065;
            int var20 = var16 << 24 | 16777215;
            var1.fill(var10, var12, var10 + var8, var12 + var9, var17);
            FLPVUi.outline(var1, var10, var12, var8, var9, var18);
            FLPVFont var21 = FLPVFont.getNoAA(11.0F);
            FLPVFont var22 = FLPVFont.getNoAA(9.0F);
            var21.drawCenteredWithShadow(var1.pose(), "ПОЗДРАВЛЯЕМ С ВАШЕЙ ДОЛЖНОСТЬЮ", var10 + var8 / 2.0F, var12 + 8, var19);
            float var23 = var12 + 26;

            for (String var25 : var22.wrap("КОНТРОЛИРУЙТЕ ИГРУ, ВЕДИТЕ ТАКТИКУ И НЕ ЗАБЫВАЙТЕ ПРО ПРАВИЛА!", var8 - 24)) {
               var22.drawCenteredWithShadow(var1.pose(), var25, var10 + var8 / 2.0F, var23, var20);
               var23 += var22.getLineHeight() + 2;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderHotbarPre(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre var0) {
      if (Minecraft.getInstance().screen instanceof ReforgerInventoryScreen) {
         var0.setCanceled(true);
      } else {
         ResourceLocation var1 = var0.getOverlay().id();
         if (var1.equals(VanillaGuiOverlay.SUBTITLES.id())) {
            var0.setCanceled(true);
         } else if (!(Minecraft.getInstance().screen instanceof FLPVRadialMenuScreen)
            || !var1.getNamespace().equals("tacz") && !var1.equals(VanillaGuiOverlay.CROSSHAIR.id())) {
            if (var1.getNamespace().equals("tacz") && var1.getPath().contains("crosshair") && Minecraft.getInstance().screen != null) {
               var0.setCanceled(true);
            } else if (!FLPVVehicleSpawnMode.active || !var1.getPath().equals("chat") && !var1.equals(VanillaGuiOverlay.CROSSHAIR.id())) {
               if (!var1.equals(VanillaGuiOverlay.CROSSHAIR.id()) || Minecraft.getInstance().player == null || !Minecraft.getInstance().player.isCreative()) {
                  if (var1.equals(VanillaGuiOverlay.HOTBAR.id())
                     || var1.equals(VanillaGuiOverlay.CROSSHAIR.id())
                     || var1.equals(VanillaGuiOverlay.PLAYER_HEALTH.id())
                     || var1.equals(VanillaGuiOverlay.FOOD_LEVEL.id())
                     || var1.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id())
                     || var1.equals(VanillaGuiOverlay.ARMOR_LEVEL.id())
                     || var1.equals(VanillaGuiOverlay.ITEM_NAME.id())
                     || var1.equals(VanillaGuiOverlay.HELMET.id())
                     || var1.equals(VanillaGuiOverlay.PORTAL.id())
                     || var1.getNamespace().equals("firstaid")
                     || var1.getNamespace().equals("parcool")
                     || var1.getNamespace().equals("compassfl") && var1.getPath().equals("compass_hud")) {
                     var0.setCanceled(true);
                  }
               }
            } else {
               var0.setCanceled(true);
            }
         } else {
            var0.setCanceled(true);
         }
      }
   }

   private static int applyAlpha(int var0, float var1) {
      int var2 = var0 >> 24 & 0xFF;
      if (var2 == 0) {
         var2 = 255;
      }

      int var3 = Math.round(var2 * var1);
      return var3 << 24 | var0 & 16777215;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onActionBarPre(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre var0) {
      if (var0.getOverlay().id().equals(VanillaGuiOverlay.RECORD_OVERLAY.id())) {
         Minecraft var1 = Minecraft.getInstance();
         if (!overlayFieldsTried) {
            overlayFieldsTried = true;

            try {
               overlayTextField = ObfuscationReflectionHelper.findField(Gui.class, "f_92990_");
               overlayTimeField = ObfuscationReflectionHelper.findField(Gui.class, "f_92991_");
            } catch (Throwable var16) {
               overlayTextField = null;
               overlayTimeField = null;
               FLPV.LOGGER.warn("Action bar fields not found, the game draws it: {}", var16.toString());
            }
         }

         if (overlayTextField != null && overlayTimeField != null && var1.player != null) {
            var0.setCanceled(true);

            try {
               Object var2 = overlayTextField.get(var1.gui);
               int var3 = overlayTimeField.getInt(var1.gui);
               if (!(var2 instanceof Component var4 && var3 > 0 && !CockpitHud.dismount(var4))) {
                  return;
               }

               float var5 = var3 - var0.getPartialTick();
               int var6 = Math.max(0, Math.min(255, (int)(var5 * 255.0F / 20.0F)));
               if (var6 <= 8) {
                  return;
               }

               String var7 = var4.getString();
               if (var7.isBlank()) {
                  return;
               }

               TextColor var8 = var4.getStyle().getColor();
               int var9 = var8 != null ? var8.getValue() : 16777215;
               GuiGraphics var10 = var0.getGuiGraphics();
               BattleHud.push(var10);

               try {
                  BattleHud.centered(
                     var10, var7, BattleHud.width() / 2.0F, BattleHud.compassY(getHotbarHudLift(var0.getPartialTick())) - 36, var6 << 24 | var9, true
                  );
               } finally {
                  BattleHud.pop(var10);
               }
            } catch (Throwable var17) {
               overlayTextField = null;
               FLPV.LOGGER.warn("Action bar draw failed: {}", var17.toString());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onChatOverlayPre(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre var0) {
      if (var0.getOverlay().id().equals(VanillaGuiOverlay.CHAT_PANEL.id())) {
         float var1 = FLPVUtils.getGuiScaleCompensation();
         if (var1 != 1.0F) {
            PoseStack var2 = var0.getGuiGraphics().pose();
            var2.pushPose();
            int var3 = var0.getWindow().getGuiScaledHeight();
            var2.translate(0.0F, var3, 0.0F);
            var2.scale(var1, var1, 1.0F);
            var2.translate(0.0F, -var3, 0.0F);
         }
      }
   }

   @SubscribeEvent
   public static void onScoreboardOverlayPre(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre var0) {
      if (var0.getOverlay().id().equals(VanillaGuiOverlay.SCOREBOARD.id())) {
         var0.setCanceled(true);
      }

      if (var0.getOverlay().id().equals(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id()) && FLPVTab.open()) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onOfferKeyInput(Key var0) {
      if (var0.getAction() == 1) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.screen == null && FLPVIncomingInteractionClient.hasActiveOffer()) {
            if (var0.getKey() != 49 && var0.getKey() != 321) {
               if (var0.getKey() == 50 || var0.getKey() == 322) {
                  if (var1.options != null && var1.options.keyHotbarSlots != null) {
                     for (KeyMapping var9 : var1.options.keyHotbarSlots) {
                        while (var9.consumeClick()) {
                        }

                        var9.setDown(false);
                     }
                  }

                  FLPVIncomingInteractionClient.declineCurrentOffer();
               }
            } else {
               if (var1.options != null && var1.options.keyHotbarSlots != null) {
                  for (KeyMapping var5 : var1.options.keyHotbarSlots) {
                     while (var5.consumeClick()) {
                     }

                     var5.setDown(false);
                  }
               }

               FLPVIncomingInteractionClient.acceptCurrentOffer();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onChatOverlayPost(net.minecraftforge.client.event.RenderGuiOverlayEvent.Post var0) {
      if (var0.getOverlay().id().equals(VanillaGuiOverlay.CHAT_PANEL.id())) {
         float var1 = FLPVUtils.getGuiScaleCompensation();
         if (var1 != 1.0F) {
            var0.getGuiGraphics().pose().popPose();
         }
      }
   }

   private static void drawCustomHotbar(Minecraft var0, GuiGraphics var1, float var2) {
      BattleHud.slots(var0, var1, prevHotbarAnimProgress + (hotbarAnimProgress - prevHotbarAnimProgress) * var2);
   }

   private static Method firstAidRenderMethod() {
      if (!FIRSTAID_RENDER_LOOKED_UP) {
         FIRSTAID_RENDER_LOOKED_UP = true;

         try {
            Class var0 = Class.forName("ichttt.mods.firstaid.client.util.PlayerModelRenderer");

            for (Method var4 : var0.getMethods()) {
               if (var4.getName().equals("renderPlayerHealth")) {
                  FIRSTAID_RENDER_METHOD = var4;
                  break;
               }
            }
         } catch (Throwable var5) {
            FIRSTAID_RENDER_METHOD = null;
         }
      }

      return FIRSTAID_RENDER_METHOD;
   }

   private static void drawCustomHealthLine(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      LocalPlayer var5 = var0.player;
      if (var5 != null) {
         Object var6 = firstAidDamageModel(var5);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         byte var7 = 44;
         byte var8 = 64;
         byte var9 = 10;
         int var10 = var3 - var8 - 6;
         FLPVUi.drawRoundedRect(var1, var9, var10, var7, var8, -1072360171);
         FLPVUi.drawRoundedOutline(var1, var9, var10, var7, var8, -1);
         boolean var11 = false;
         Method var12 = var6 == null ? null : firstAidRenderMethod();
         if (var12 != null) {
            byte var13 = 4;
            float var14 = (var8 - 2 * var13) / 64.0F;
            float var15 = 32.0F * var14;
            float var16 = var9 + (var7 - var15) / 2.0F;
            float var17 = var10 + var13;
            PoseStack var18 = var1.pose();
            var1.enableScissor(var9 + 2, var10 + 2, var9 + var7 - 2, var10 + var8 - 2);
            var18.pushPose();
            var18.translate(var16, var17, 0.0F);
            var18.scale(var14, var14, 1.0F);

            try {
               var12.invoke(null, var18, var6, Boolean.FALSE, var1, Boolean.FALSE, 0.0F, 0.0F);
               var11 = true;
            } catch (Throwable var20) {
            }

            var18.popPose();
            var1.disableScissor();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         }

         if (!var11) {
            drawFallbackBody(var0, var1, var6, var9, var10);
         }

         RenderSystem.disableBlend();
      }
   }

   private static Object firstAidDamageModel(Player var0) {
      try {
         Class var1 = Class.forName("ichttt.mods.firstaid.api.CapabilityExtendedHealthSystem");
         return var1.getField("INSTANCE").get(null) instanceof Capability var3 ? var0.getCapability(var3).orElse(null) : null;
      } catch (Throwable var4) {
         return null;
      }
   }

   private static void drawFallbackBody(Minecraft var0, GuiGraphics var1, Object var2, int var3, int var4) {
      LocalPlayer var5 = var0.player;
      float var6 = var5 != null ? var5.getHealth() : 20.0F;
      float var7 = var5 != null ? Math.max(1.0F, var5.getMaxHealth()) : 20.0F;
      float var8 = Math.max(0.0F, Math.min(1.0F, var6 / var7));
      boolean var9 = var5 != null && var5.hurtTime > 0;
      boolean var10 = var5 != null && (!var5.isAlive() || var5.isDeadOrDying() || FLPVClientData.isKnocked(var5.getUUID()));
      int var11 = -14498466;
      int var12 = -14498466;
      int var13 = -14498466;
      int var14 = -14498466;
      int var15 = -14498466;
      int var16 = -14498466;
      int var17 = -14498466;
      int var18 = -14498466;
      if (var2 != null) {
         var11 = getPartColor(var2, "HEAD");
         var12 = getPartColor(var2, "BODY");
         var13 = getPartColor(var2, "LEFT_ARM");
         var14 = getPartColor(var2, "RIGHT_ARM");
         var15 = getPartColor(var2, "LEFT_LEG");
         var16 = getPartColor(var2, "RIGHT_LEG");
         var17 = getPartColor(var2, "LEFT_FOOT");
         var18 = getPartColor(var2, "RIGHT_FOOT");
      } else if (var10) {
         var18 = -1096636;
         var17 = -1096636;
         var16 = -1096636;
         var15 = -1096636;
         var14 = -1096636;
         var13 = -1096636;
         var12 = -1096636;
         var11 = -1096636;
      } else {
         var12 = healthToColor(var8, var9);
         var11 = healthToColor(var8 <= 0.5F ? var8 * 1.5F : 1.0F, var9);
         var13 = var14 = healthToColor(var8 <= 0.7F ? var8 / 0.7F : 1.0F, false);
         var15 = var16 = healthToColor(var8 <= 0.85F ? var8 / 0.85F : 1.0F, false);
         var17 = var18 = healthToColor(var8 <= 0.85F ? var8 / 0.85F : 1.0F, false);
      }

      drawFallbackPart(var1, var3 + 18, var4 + 8, 8, 8, var11, true);
      drawFallbackPart(var1, var3 + 16, var4 + 17, 12, 18, var12, false);
      drawFallbackPart(var1, var3 + 12, var4 + 17, 4, 16, var13, false);
      drawFallbackPart(var1, var3 + 28, var4 + 17, 4, 16, var14, false);
      drawFallbackPart(var1, var3 + 16, var4 + 36, 5, 14, var15, false);
      drawFallbackPart(var1, var3 + 22, var4 + 36, 5, 14, var16, false);
      drawFallbackPart(var1, var3 + 16, var4 + 51, 5, 4, var17, false);
      drawFallbackPart(var1, var3 + 22, var4 + 51, 5, 4, var18, false);
   }

   private static int healthToColor(float var0, boolean var1) {
      if (var1) {
         return -52429;
      } else if (var0 >= 0.85F) {
         return -14498466;
      } else if (var0 >= 0.55F) {
         return -1395960;
      } else if (var0 >= 0.25F) {
         return -13787655;
      } else {
         return var0 > 0.0F ? -1096636 : -11840157;
      }
   }

   private static void drawFallbackPart(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, boolean var6) {
      int var7 = darkenColor(var5);
      int var8 = darkenColor(var7);
      int var9 = lightenColor(var5);
      var0.fill(var1, var2, var1 + var3, var2 + var4, var5);
      var0.fill(var1, var2, var1 + 1, var2 + var4, var7);
      var0.fill(var1 + var3 - 1, var2 + 1, var1 + var3, var2 + var4, var8);
      var0.fill(var1 + 1, var2, var1 + var3 - 1, var2 + 1, var9);
      var0.fill(var1 + 1, var2 + var4 - 1, var1 + var3 - 1, var2 + var4, var7);
      if (var3 >= 10 && var4 >= 14) {
         var0.fill(var1 + 3, var2 + 3, var1 + var3 - 3, var2 + 4, var9);
         var0.fill(var1 + var3 / 2, var2 + 5, var1 + var3 / 2 + 1, var2 + var4 - 4, var7);
      }

      if (var6) {
         var0.fill(var1 + 2, var2 + 2, var1 + 3, var2 + 3, -16119286);
         var0.fill(var1 + var3 - 3, var2 + 2, var1 + var3 - 2, var2 + 3, -16119286);
         var0.fill(var1 + 2, var2 + var4 - 3, var1 + var3 - 2, var2 + var4 - 2, -16119286);
      }
   }

   private static int getPartColor(Object var0, String var1) {
      try {
         Object var2 = var0.getClass().getField(var1).get(var0);
         if (var2 == null) {
            return -14498466;
         } else {
            float var3 = var2.getClass().getField("currentHealth").getFloat(var2);
            float var4 = ((Number)var2.getClass().getMethod("getMaxHealth").invoke(var2)).floatValue();
            if (var4 <= 0.0F) {
               return -14498466;
            } else {
               float var5 = var3 / var4;
               if (var5 >= 0.75F) {
                  return -14498466;
               } else if (var5 >= 0.5F) {
                  return -1395960;
               } else {
                  return var5 >= 0.25F ? -13787655 : -1096636;
               }
            }
         }
      } catch (Throwable var6) {
         return -14498466;
      }
   }

   private static int darkenColor(int var0) {
      int var1 = var0 & 0xFF000000;
      int var2 = (var0 >> 16 & 0xFF) * 2 / 3;
      int var3 = (var0 >> 8 & 0xFF) * 2 / 3;
      int var4 = (var0 & 0xFF) * 2 / 3;
      return var1 | var2 << 16 | var3 << 8 | var4;
   }

   private static int lightenColor(int var0) {
      int var1 = var0 & 0xFF000000;
      int var2 = Math.min(255, (var0 >> 16 & 0xFF) + 42);
      int var3 = Math.min(255, (var0 >> 8 & 0xFF) + 42);
      int var4 = Math.min(255, (var0 & 0xFF) + 42);
      return var1 | var2 << 16 | var3 << 8 | var4;
   }

   private static void drawCustomCompass(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (var0.player != null) {
         boolean var5 = true;
         ItemStack var6 = var0.player.getMainHandItem();
         ItemStack var7 = var0.player.getOffhandItem();
         if (!var6.isEmpty()) {
            ResourceLocation var8 = ForgeRegistries.ITEMS.getKey(var6.getItem());
            if (var8 != null && var8.getNamespace().equals("compassfl") && var8.getPath().equals("compass")) {
               var5 = true;
            }
         }

         if (!var7.isEmpty() && !var5) {
            ResourceLocation var39 = ForgeRegistries.ITEMS.getKey(var7.getItem());
            if (var39 != null && var39.getNamespace().equals("compassfl") && var39.getPath().equals("compass")) {
               var5 = true;
            }
         }

         if (var5) {
            if (var5) {
               float var41 = CockpitHud.strip(var4);
               if (var41 > 0.01F) {
                  var1.pose().pushPose();
                  var1.pose().translate(0.0F, (1.0F - var41) * 40.0F, 0.0F);
                  ModernHudRenderer.renderCompass(var0, var1, getHotbarHudLift(var4));
                  var1.pose().popPose();
               }
            } else {
               int var40 = var2 / 2;
               short var9 = 240;
               int var10 = var40 - var9 / 2;
               int var11 = var40 + var9 / 2;
               float var12 = prevHotbarAnimProgress + (hotbarAnimProgress - prevHotbarAnimProgress) * var4;
               float var14 = 1.0F - (float)Math.pow(1.0 - var12, 5.0);
               int var15 = var3 - 24 - (int)(var14 * 26.0F);
               float var16 = var0.player.getYRot();
               float var17 = (var16 % 360.0F + 360.0F) % 360.0F;

               for (byte var18 = 0; var18 < var9; var18 += 2) {
                  int var19 = var10 + var18;
                  float var20 = 1.0F - Math.abs(var19 + 1 - var40) / (var9 / 2.0F);
                  float var21 = (float)Math.sin(var20 * Math.PI / 2.0);
                  if (var21 < 0.0F) {
                     var21 = 0.0F;
                  }

                  int var22 = Math.round(204.0F * var21);
                  int var23 = var22 << 24 | 657930;
                  var1.fill(var19, var15 - 23, var19 + 2, var15 + 13, var23);
               }

               var1.fill(var10, var15, var11, var15 + 1, 872415231);
               int var42 = (int)Math.floor(var17 - 60.0F);
               int var43 = (int)Math.ceil(var17 + 60.0F);
               ResourceLocation var44 = new ResourceLocation("flpv", "minecraft_ten_two");

               for (int var45 = var42; var45 <= var43; var45++) {
                  float var49 = (var45 - var17 + 540.0F) % 360.0F - 180.0F;
                  if (var49 >= -60.0F && var49 <= 60.0F) {
                     int var53 = var40 + (int)(var49 * 2.0F);
                     if (var53 >= var10 && var53 <= var11) {
                        int var24 = (var45 % 360 + 360) % 360;
                        if (var24 % 15 == 0) {
                           var1.fill(var53, var15 - 5, var53 + 1, var15, -1426063361);
                           if (Math.abs(var53 - var40) >= 10) {
                              String var25 = getCompassLabel(var24);
                              MutableComponent var26 = Component.literal(var25).withStyle(var1x -> var1x.withFont(var44));
                              int var27 = var0.font.width(var26);
                              var1.drawString(var0.font, var26, var53 - var27 / 2, var15 + 4, -1996488705, false);
                           }
                        } else if (var24 % 5 == 0) {
                           var1.fill(var53, var15 - 3, var53 + 1, var15, 1728053247);
                        } else {
                           var1.fill(var53, var15 - 1, var53 + 1, var15, 872415231);
                        }
                     }
                  }
               }

               for (CapturePoint var50 : FLPVClientData.points()) {
                  double var54 = var50.x() - var0.player.getX();
                  double var58 = var50.z() - var0.player.getZ();
                  double var62 = Math.atan2(-var54, var58);
                  double var29 = Math.toDegrees(var62);
                  float var31 = (float)((var29 % 360.0 + 360.0) % 360.0);
                  float var32 = (var31 - var17 + 540.0F) % 360.0F - 180.0F;
                  if (var32 >= -60.0F && var32 <= 60.0F) {
                     int var33 = var40 + (int)(var32 * 2.0F);
                     if (var33 >= var10 && var33 <= var11) {
                        int var34;
                        if (var50.capturing() && var50.capturingTeam() != CapturePoint.Owner.NEUTRAL) {
                           boolean var35 = System.currentTimeMillis() / 350L % 2L == 0L;
                           if (var35) {
                              var34 = var50.capturingTeam().color() | 0xFF000000;
                           } else {
                              var34 = var50.owner() == CapturePoint.Owner.NEUTRAL ? -1 : var50.owner().color() | 0xFF000000;
                           }
                        } else {
                           var34 = var50.owner() == CapturePoint.Owner.NEUTRAL ? -1 : var50.owner().color() | 0xFF000000;
                        }

                        int var68 = var15 - 15;
                        var1.fill(var33 - 5, var68, var33 + 6, var68 + 11, var34);
                        String var36 = String.valueOf(var50.letter()).toUpperCase();
                        MutableComponent var37 = Component.literal(var36).withStyle(var1x -> var1x.withFont(var44));
                        int var38 = var0.font.width(var37);
                        var1.drawString(var0.font, var37, var33 - var38 / 2, var68 + 2, -16777216, false);
                     }
                  }
               }

               for (FLPVClientData.Ping var51 : FLPVClientData.getActivePings()) {
                  double var55 = var51.x - var0.player.getX();
                  double var59 = var51.z - var0.player.getZ();
                  double var63 = Math.sqrt(var55 * var55 + var59 * var59);
                  if (!(var63 > 150.0) || var51.map) {
                     double var64 = Math.atan2(-var55, var59);
                     double var65 = Math.toDegrees(var64);
                     float var66 = (float)((var65 % 360.0 + 360.0) % 360.0);
                     float var67 = (var66 - var17 + 540.0F) % 360.0F - 180.0F;
                     if (var67 >= -60.0F && var67 <= 60.0F) {
                        int var69 = var40 + (int)(var67 * 2.0F);
                        if (var69 >= var10 && var69 <= var11) {
                           String var70 = "◆";
                           int var71 = var0.font.width(var70);
                           int var72 = var15 - 11;
                           var1.drawString(var0.font, var70, var69 - var71 / 2, var72, -52429, true);
                        }
                     }
                  }
               }

               String var48 = String.format(Locale.US, "%03d", Math.round(var17));
               MutableComponent var52 = Component.literal(var48).withStyle(var1x -> var1x.withFont(var44));
               int var56 = var0.font.width(var52);
               int var57 = var56 + 8;
               byte var60 = 12;
               int var61 = var15 - 18;
               var1.fill(var40 - var57 / 2, var61, var40 + var57 / 2, var61 + var60, -301463032);
               FLPVMenusDesign.drawOutline(var1, var40 - var57 / 2, var61, var57, var60, 1, -1);
               var1.drawString(var0.font, var52, var40 - var56 / 2, var61 + (var60 - 9) / 2 + 1, -1, false);
               var1.fill(var40, var15 - 9, var40 + 1, var15 + 6, -14053663);
            }
         }
      }
   }

   private static String getCompassLabel(int var0) {
      switch (var0) {
         case 0:
         case 360:
            return "S";
         case 45:
            return "SW";
         case 90:
            return "W";
         case 135:
            return "NW";
         case 180:
            return "N";
         case 225:
            return "NE";
         case 270:
            return "E";
         case 315:
            return "SE";
         default:
            return String.format(Locale.US, "%03d", var0);
      }
   }

   @SubscribeEvent
   public static void onCustomizeChat(Chat var0) {
      if (!(Minecraft.getInstance().screen instanceof ChatScreen)) {
         var0.setPosY(var0.getPosY() - 15);
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && var1.screen == null) {
         int var2 = var1.getWindow().getGuiScaledWidth();
         int var3 = var1.getWindow().getGuiScaledHeight();
         float var4 = var0.getPartialTick();
         if (!var1.player.isSpectator()) {
            if (!FLPVVehicleSpawnMode.active) {
               if (!FLPVBuildMode.active) {
                  FLPVConcussionFX.renderVignette(var0.getGuiGraphics());
                  FLPVMedicalDebuffs.renderHeadInjuryVignette(var0.getGuiGraphics());
                  drawCustomHotbar(var1, var0.getGuiGraphics(), var4);
                  drawCustomCompass(var1, var0.getGuiGraphics(), var2, var3, var4);
                  FLPVHealthBarRenderer.render(var1, var0.getGuiGraphics(), var2, var3, var4);
                  drawStaminaBar(var1, var0.getGuiGraphics(), var2, var3, var4);
                  drawRankUpBanner(var1, var0.getGuiGraphics(), var2, var3, var4);
                  drawMortarActionTimer(var1, var0.getGuiGraphics(), var2, var3, var4);
                  FLPVAreaHud.render(var1, var0.getGuiGraphics(), var2, var3);
                  FLPVVehicleFlipHud.render(var1, var0.getGuiGraphics(), var2, var3);
                  FLPVVehicleHintsHud.render(var1, var0.getGuiGraphics(), var4);
                  FLPVHandsHud.render(var1, var0.getGuiGraphics(), var2, var3);
                  WeedHud.render(var1, var0.getGuiGraphics(), var2, var3);
                  VoicePlates.render(var1, var0.getGuiGraphics());
                  drawLocationSuppliesPanel(var1, var0.getGuiGraphics(), var2, var3);
                  drawTableInteractionPrompt(var1, var0.getGuiGraphics(), var2, var3, var4);
                  FLPVReviveHudRenderer.render(var1, var0.getGuiGraphics(), var2, var3, var4);
                  FLPVHitMarkerRenderer.render(var1, var0.getGuiGraphics(), var2, var3, var4);
                  FLPVNpcDialogueClient.renderHud(var0.getGuiGraphics(), var2, var3, getHotbarHudLift(var4));
                  FLPVIncomingInteractionClient.renderHud(var0.getGuiGraphics(), var2, var3, getHotbarHudLift(var4));
                  CockpitHud.render(var1, var0.getGuiGraphics(), var4, getHotbarHudLift(var4));
                  float var5 = CockpitHud.rest(var4) * (1.0F - DecorHintsHud.shown(var4));
                  if (!FLPVTab.open() && var5 > 0.01F) {
                     PoseStack var6 = var0.getGuiGraphics().pose();
                     var6.pushPose();
                     var6.translate((1.0F - var5) * var2 * 0.3F, 0.0F, 0.0F);
                     FLPVScoreboardRenderer.render(var1, var0.getGuiGraphics(), var2, var3, var4);
                     var6.popPose();
                  }
               }
            }
         }
      }
   }

   private static void drawCustomRankHUD(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      int var5 = FLPVClientData.clientRankXp;
      int var6 = FLPVLevels.getRankIndex(var5);
      String var7 = FLPVLevels.getRankNameForIndex(var6).toUpperCase(Locale.ROOT);
      byte var8 = 10;
      int var9 = var3 - 70 - 24 - 4;
      byte var10 = 14;
      byte var11 = 4;
      ResourceLocation var12 = new ResourceLocation("flpv", "minecraft_ten_two");
      FLPVRankIcons.drawIconWithLabel(var1, var0.font, var6, var7, var12, var8, var9, var10, var11, -1);
      int var13 = FLPVRankIcons.rankLabelRowHeight(var10);
      int var14 = var9 + var13 + 4;
      byte var15 = 80;
      byte var16 = 3;
      float var17 = FLPVLevels.getProgressRatio(var5);
      int var18 = (int)(var15 * var17);
      var1.fill(var8, var14, var8 + var15, var14 + var16, -13710223);
      if (var18 > 0) {
         var1.fill(var8, var14, var8 + var18, var14 + var16, -13721346);
      }

      if (FLPVClientData.xpReasonTimer > 0) {
         int var19 = var14 + 5;
         String var20 = FLPVClientData.lastXpGainReason;
         MutableComponent var21 = Component.literal(var20).withStyle(var1x -> var1x.withFont(var12));
         var1.drawString(var0.font, var21, var8, var19, -13721346, false);
      }
   }

   @SubscribeEvent
   public static void onScreenRenderPost(net.minecraftforge.client.event.ScreenEvent.Render.Post var0) {
      Screen var1 = var0.getScreen();
      if (var1 instanceof ChatScreen) {
         Minecraft var2 = Minecraft.getInstance();
         if (var2.player != null && var2.level != null) {
            int var3 = var2.getWindow().getGuiScaledWidth();
            int var4 = var2.getWindow().getGuiScaledHeight();
            FLPVNpcDialogueClient.renderHud(var0.getGuiGraphics(), var3, var4, 0);
         }
      } else if (var1 != null && var1.getClass().getName().equals("mcinterface1201.BuilderGUI")) {
         try {
            Field var10 = var1.getClass().getField("gui");
            Object var11 = var10.get(var1);
            if (var11 != null) {
               String var12 = var11.getClass().getName();
               if (var12.equals("minecrafttransportsimulator.guis.instances.GUIHUD") || var12.equals("minecrafttransportsimulator.guis.instances.GUIOverlay")) {
                  Minecraft var5 = Minecraft.getInstance();
                  if (var5.player != null && var5.level != null) {
                     GuiGraphics var6 = var0.getGuiGraphics();
                     int var7 = var5.getWindow().getGuiScaledWidth();
                     float var8 = var0.getPartialTick();
                     drawOurHUD(var5, var6, var7, var8);
                  }
               }
            }
         } catch (Exception var9) {
         }
      }
   }

   @SubscribeEvent
   public static void onComputeCameraAngles(ComputeCameraAngles var0) {
      FLPVConcussionFX.applyCameraAngles(var0);
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null) {
         FLPVMedicalDebuffs.applyCameraDebuffs(var0, var1.player);
      }
   }

   @SubscribeEvent
   public static void onMovementInput(MovementInputUpdateEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null) {
         if ((!var1.player.isSpectator() || var1.player.hasPermissions(2)) && FLPVClientData.authenticated && !FLPVClientData.isKnocked(var1.player.getUUID())) {
            if (FLPVClientData.draggedPlayerUuid != null) {
               Input var4 = var0.getInput();
               if (var4.forwardImpulse > 0.0F) {
                  var4.forwardImpulse = 0.0F;
                  var4.up = false;
               }

               var4.leftImpulse = 0.0F;
               var4.left = false;
               var4.right = false;
            } else {
               FLPVTaczMovementCompat.handleMovementInput(var0.getInput());
               float var5 = FLPVMedicalDebuffs.getLegMovementMultiplier(var1.player);
               if (var5 < 0.999F) {
                  Input var3 = var0.getInput();
                  var3.forwardImpulse *= var5;
                  var3.leftImpulse *= var5;
               }
            }
         } else {
            Input var2 = var0.getInput();
            var2.forwardImpulse = 0.0F;
            var2.leftImpulse = 0.0F;
            var2.up = false;
            var2.down = false;
            var2.left = false;
            var2.right = false;
            var2.jumping = false;
            var2.shiftKeyDown = false;
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            Camera var2 = var0.getCamera();
            PoseStack var3 = var0.getPoseStack();
            FLPVShockwaveRenderer.render(var3, var2, var0.getPartialTick());
            FLPVAirstrikeTrackWorldRenderer.render(var3, var2, var0.getPartialTick());
         }
      }
   }

   private static void resetGunOperator(LocalPlayer var0) {
      try {
         if (!gunOperatorChecked) {
            gunOperatorChecked = true;
            Class var1 = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
            gunFromLocal = var1.getMethod("fromLocalPlayer", LocalPlayer.class);
         }

         if (gunFromLocal == null) {
            return;
         }

         Object var4 = gunFromLocal.invoke(null, var0);
         if (var4 == null) {
            return;
         }

         if (gunDataHolder == null) {
            gunDataHolder = var4.getClass().getMethod("getDataHolder");
         }

         Object var2 = gunDataHolder.invoke(var4);
         if (var2 == null) {
            return;
         }

         if (gunHolderReset == null) {
            gunHolderReset = var2.getClass().getMethod("reset");
         }

         gunHolderReset.invoke(var2);
      } catch (Throwable var3) {
      }
   }

   private static PlayerInfo getPlayerInfoReflectively(AbstractClientPlayer var0) {
      ClientPacketListener var1 = Minecraft.getInstance().getConnection();
      if (var1 != null) {
         return var1.getPlayerInfo(var0.getUUID());
      } else {
         try {
            Method var2 = null;

            try {
               var2 = AbstractClientPlayer.class.getDeclaredMethod("getPlayerInfo");
            } catch (NoSuchMethodException var10) {
               try {
                  var2 = AbstractClientPlayer.class.getDeclaredMethod("m_108252_");
               } catch (NoSuchMethodException var9) {
                  for (Method var8 : AbstractClientPlayer.class.getDeclaredMethods()) {
                     if (var8.getReturnType() == PlayerInfo.class && var8.getParameterCount() == 0) {
                        var2 = var8;
                        break;
                     }
                  }
               }
            }

            if (var2 != null) {
               var2.setAccessible(true);
               return (PlayerInfo)var2.invoke(var0);
            }
         } catch (Exception var11) {
         }

         return null;
      }
   }

   @SubscribeEvent
   public static void onScreenshot(ScreenshotEvent var0) {
      File var1 = var0.getScreenshotFile();
      CompletableFuture.runAsync(() -> {
         try {
            for (int var1x = 30; !var1.exists() && var1x > 0; var1x--) {
               Thread.sleep(100L);
            }

            if (var1.exists()) {
               BufferedImage var2 = ImageIO.read(var1);
               if (var2 != null) {
                  ImageTransferable var3 = new ImageTransferable(var2);
                  Toolkit.getDefaultToolkit().getSystemClipboard().setContents(var3, null);
                  FLPV.LOGGER.info("[ScreenshotMod] Successfully copied screenshot to clipboard: " + var1.getName());
               } else {
                  FLPV.LOGGER.error("[ScreenshotMod] Failed to read screenshot image file: " + var1.getName());
               }
            } else {
               FLPV.LOGGER.error("[ScreenshotMod] Screenshot file was not created in time: " + var1.getName());
            }
         } catch (Exception var4) {
            FLPV.LOGGER.error("[ScreenshotMod] Error copying screenshot to clipboard: ", var4);
         }
      });
   }

   public static Vec3 projectWorldToScreen(Minecraft var0, Vec3 var1, int var2, int var3) {
      if (var0.gameRenderer == null || var0.gameRenderer.getMainCamera() == null) {
         return null;
      } else if (FLPVWorldProjection.available()) {
         return FLPVWorldProjection.project(var1, var2, var3);
      } else {
         Camera var4 = var0.gameRenderer.getMainCamera();
         Vec3 var5 = var4.getPosition();
         Vec3 var6 = var1.subtract(var5);
         Vector3f var7 = var4.getLookVector();
         double var8 = var6.x * var7.x() + var6.y * var7.y() + var6.z * var7.z();
         if (var8 <= 0.15) {
            return null;
         } else {
            Quaternionf var10 = new Quaternionf(var4.rotation()).conjugate();
            Vector3f var11 = new Vector3f((float)var6.x, (float)var6.y, (float)var6.z);
            var10.transform(var11);
            double var12 = ((Integer)var0.options.fov().get()).intValue();
            double var14 = Math.toRadians(var12 * 0.5);
            double var16 = Math.tan(var14);
            double var18 = var2 / Math.max(1.0, (double)var3);
            double var20 = var2 * 0.5 + -var11.x / (var11.z * var16 * var18) * (var2 * 0.5);
            double var22 = var3 * 0.5 + -var11.y / (var11.z * var16) * (var3 * 0.5);
            return new Vec3(var20, var22, var8);
         }
      }
   }

   public static boolean isCorpseEntity(Entity var0) {
      if (var0 == null) {
         return false;
      } else if (var0 instanceof RagdollEntity var3) {
         return var3.isCorpse();
      } else {
         String var1 = var0.getClass().getName().toLowerCase(Locale.ROOT);
         if (var1.contains("corpse")) {
            return true;
         } else {
            String var2 = var0.getType().getDescriptionId().toLowerCase(Locale.ROOT);
            return var2.contains("corpse") || var2.contains("труп");
         }
      }
   }

   public static Entity findTargetedCorpse(Minecraft var0, float var1) {
      if (var0.player != null && var0.level != null) {
         if (isCorpseEntity(var0.crosshairPickEntity) && var0.player.distanceToSqr(var0.crosshairPickEntity) <= 25.0) {
            return var0.crosshairPickEntity;
         } else {
            Vec3 var2 = var0.player.getEyePosition(var1);
            Vec3 var3 = var0.player.getViewVector(var1);
            Vec3 var4 = var2.add(var3.scale(4.0));
            AABB var5 = var0.player.getBoundingBox().inflate(4.5);
            double var6 = 16.0;
            Entity var8 = null;

            for (Entity var10 : var0.level.getEntities(var0.player, var5, FLPVClientForgeEvents::isCorpseEntity)) {
               if (var10 instanceof CorpseEntity var11) {
                  double var12 = BodyAimClient.aim(var11, var2, var4);
                  if (var12 >= 0.0 && var12 * var12 < var6) {
                     var6 = var12 * var12;
                     var8 = var10;
                  }

                  if (var12 >= 0.0) {
                     continue;
                  }
               }

               AABB var15 = var10.getBoundingBox().inflate(var10 instanceof CorpseEntity ? 0.15 : 0.5);
               Optional var16 = var15.clip(var2, var4);
               if (var16.isPresent()) {
                  double var13 = var2.distanceToSqr((Vec3)var16.get());
                  if (var13 < var6) {
                     var6 = var13;
                     var8 = var10;
                  }
               }
            }

            return var8;
         }
      } else {
         return null;
      }
   }

   public static Entity findNearestCorpse(Minecraft var0, double var1) {
      if (var0.player != null && var0.level != null) {
         AABB var3 = var0.player.getBoundingBox().inflate(var1);
         double var4 = var1 * var1;
         Entity var6 = null;

         for (Entity var8 : var0.level.getEntities(var0.player, var3, FLPVClientForgeEvents::isCorpseEntity)) {
            double var9 = var0.player.distanceToSqr(var8);
            if (var9 <= var4) {
               var4 = var9;
               var6 = var8;
            }
         }

         return var6;
      } else {
         return null;
      }
   }

   public static boolean isTeammateEntity(Minecraft var0, Entity var1) {
      if (var1 == null || var0 == null || var0.player == null) {
         return false;
      } else if (var1 == var0.player) {
         return true;
      } else {
         Object var2 = null;
         Object var3 = null;
         if (var1 instanceof Player var4) {
            var2 = var4.getUUID();
            var3 = var4.getGameProfile().getName();
         } else {
            var2 = FLPVKnockState.getDownedPlayerUUID(var1.getId());
            var3 = var1.getDisplayName().getString();
         }

         if (var2 != null) {
            if (FLPVClientData.isTeammate((UUID)var2)) {
               return true;
            }

            for (LeaderInfo var5 : FLPVClientData.teammates()) {
               if (var5.uuid().equals(var2)) {
                  return true;
               }
            }
         }

         if (var3 instanceof String var3s && !var3s.isBlank()) {
            for (LeaderInfo var10 : FLPVClientData.teammates()) {
               if (var10.name().equalsIgnoreCase((String)var3)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private static boolean dragCorpse(Minecraft var0) {
      if (var0.screen == null
         && var0.player != null
         && var0.level != null
         && var0.gameMode != null
         && var0.player.isShiftKeyDown()
         && !var0.player.isPassenger()
         && ClientDownedState.localDraggingEntityId() < 0) {
         Entity var1 = draggedCorpse < 0 ? null : var0.level.getEntity(draggedCorpse);
         draggedCorpse = -1;
         if (var1 == null || var0.player.distanceToSqr(var1) > 36.0) {
            Vec3 var2 = var0.player.getEyePosition();
            if (RagdollifiedApi.raycast(var2, var2.add(var0.player.getLookAngle().scale(5.0)), ClientDownedState::isDowned).isPresent()) {
               return false;
            }

            var1 = findTargetedCorpse(var0, 1.0F);
            if (!(var1 instanceof CorpseEntity)) {
               return false;
            }

            draggedCorpse = var1.getId();
         }

         var0.gameMode.interact(var0.player, var1, InteractionHand.MAIN_HAND);
         return true;
      } else {
         return false;
      }
   }

   public static void lootCorpse(Entity var0) {
      if (var0 != null) {
         if (var0 instanceof RagdollEntity var1) {
            FLPVNetwork.CHANNEL.sendToServer(new FLPVRagdollInteractPacket(var1.getId(), FLPVRagdollInteractPacket.Action.LOOT_CORPSE));
         } else {
            FLPVNetwork.sendToServerSafe(new OpenReforgerInventoryPacket(var0.getId()));
         }
      }
   }

   private static void drawTableInteractionPrompt(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (FLPVNpcDialogueClient.isActive()) {
         hasActiveContextTarget = false;
         contextPromptAlpha = 0.0F;
      } else {
         hasActiveContextTarget = false;
         isMaintenanceTarget = false;
         contextAnchorCrosshair = false;
         Vec3 var5 = null;
         String var6 = null;
         if (var0.player != null && var0.level != null && var0.screen == null && !FLPVKnockState.isKnocked(var0.player.getUUID())) {
            Entity var7 = findTargetedCorpse(var0, var4);
            Entity var8 = FLPVNpcPlateHud.targetAny(var0, var4, 5.0);
            FLPVDummyEntity var9 = var8 instanceof FLPVDummyEntity var10 ? var10 : null;
            FLPVTerminalEntity var39 = var8 instanceof FLPVTerminalEntity var11 ? var11 : null;
            FLPVFactoryClient.Target var41 = FLPVFactoryClient.currentTarget(var0, var4);
            Entity var12 = FLPVUgonkaClient.target(var0, var4, false);
            if (var41 != null) {
               hasActiveContextTarget = true;
               contextAnchorCrosshair = true;
               var5 = var41.center();
               contextKeyText = var41.key();
               contextActionText = var41.action();
               contextAccentColor = var41.color();
            } else if (var7 != null && var0.player.distanceToSqr(var7) <= 25.0) {
               hasActiveContextTarget = true;
               var5 = var7.getBoundingBox().getCenter();
               var6 = var7 instanceof CorpseEntity var45 ? var45.getRenderData().getString("Name") : var7.getDisplayName().getString();
            } else if (BodyAimClient.fresh(var0) >= 0) {
               hasActiveContextTarget = true;
               var5 = BodyAimClient.freshAt();
               var6 = BodyAimClient.freshName();
            } else if (var0.crosshairPickEntity != null && ClientDownedState.isDowned(var0.crosshairPickEntity.getId())) {
               contextPromptAlpha = 0.0F;
            } else if (var9 != null) {
               hasActiveContextTarget = true;
               var5 = var9.getBoundingBox().getCenter();
               contextKeyText = "ПКМ";
               if (var9.isFactory()) {
                  contextActionText = "ОТКРЫТЬ ЗАВОД";
                  contextAccentColor = 16765243;
               } else if (var9.isMine()) {
                  contextActionText = "СДАТЬ РУДУ";
                  contextAccentColor = 16765243;
               } else if (var9.isWarehouse()) {
                  contextActionText = "ОТКРЫТЬ СКЛАД";
                  contextAccentColor = 5949695;
               } else if (var9.isHelper()) {
                  contextActionText = "ЗАДАТЬ ВОПРОС";
                  contextAccentColor = 4971645;
               } else if (var9.isWeedDealer()) {
                  contextActionText = "КУПИТЬ ТОВАР";
                  contextAccentColor = 10215773;
               } else if (var9.isGunsmith()) {
                  contextActionText = "ВЗЯТЬ ОРУЖИЕ В ТИР";
                  contextAccentColor = 16765243;
               } else if (var9.isTrader()) {
                  contextActionText = "КУПИТЬ ТОВАР";
                  contextAccentColor = 16765243;
               } else if (var9.isRent()) {
                  contextActionText = "АРЕНДОВАТЬ МАШИНУ";
                  contextAccentColor = 16765243;
               } else if (var9.isLumber()) {
                  contextActionText = "ВЫБРАТЬ СМЕНУ";
                  contextAccentColor = 16765243;
               } else if (var9.isPbr()) {
                  contextActionText = "ПЕРЕБРОСКА";
                  contextAccentColor = 16765243;
               } else if (var9.isHousing()) {
                  contextActionText = "АРЕНДА ЖИЛЬЯ";
                  contextAccentColor = 16765243;
               } else if (var9.isLicenser()) {
                  contextActionText = "СДАТЬ ЭКЗАМЕН";
                  contextAccentColor = 16765243;
               } else {
                  contextActionText = "НАЧАТЬ РАЗГОВОР";
                  contextAccentColor = 4971645;
               }
            } else if (var39 != null) {
               hasActiveContextTarget = true;
               var5 = var39.getBoundingBox().getCenter();
               contextKeyText = "ПКМ";
               contextActionText = "ОТКРЫТЬ ТЕРМИНАЛ";
               contextAccentColor = 16765243;
            } else if (var12 != null) {
               hasActiveContextTarget = true;
               var5 = var12.position().add(0.0, Math.max(0.9, var12.getBbHeight() * 0.7), 0.0);
               contextKeyText = "ПКМ";
               if (FLPVUgonkaClient.holdsLockpick(var0)) {
                  contextActionText = "ВЗЛОМАТЬ ЗАМОК";
                  contextAccentColor = 16765243;
               } else {
                  contextActionText = "ЗАПЕРТО · НУЖНА ОТМЫЧКА";
                  contextAccentColor = 8688547;
               }
            } else if (var0.hitResult instanceof BlockHitResult var13
               && var0.hitResult.getType() == Type.BLOCK
               && var0.player.getEyePosition(1.0F).distanceTo(var13.getLocation()) <= 5.0) {
               BlockState var44 = var0.level.getBlockState(var13.getBlockPos());
               if (var44.is((net.minecraft.world.level.block.Block)FLPVBlocks.MAIN_TENT.get()) || var44.getBlock() instanceof MainTentBlock) {
                  hasActiveContextTarget = true;
                  var5 = Vec3.atCenterOf(var13.getBlockPos());
                  contextKeyText = "[H]";
                  contextActionText = "ВЗАИМОДЕЙСТВОВАТЬ";
                  contextAccentColor = 3055870;
               } else if (var44.getBlock() instanceof StructureCollisionBlock) {
                  hasActiveContextTarget = true;
                  isMaintenanceTarget = true;
                  var5 = Vec3.atCenterOf(var13.getBlockPos());
                  contextKeyText = "[H]";
                  contextActionText = "ТЕХНИЧЕСКОЕ ОБСЛУЖИВАНИЕ";
                  contextAccentColor = 3718648;
               } else if (WeedPotHint.of(var0, var13.getBlockPos()) != null) {
                  WeedPotHint var15 = WeedPotHint.of(var0, var13.getBlockPos());
                  hasActiveContextTarget = true;
                  var5 = Vec3.atCenterOf(var13.getBlockPos());
                  contextKeyText = var15.key();
                  contextActionText = var15.text();
                  contextAccentColor = var15.color();
               } else if (FLPVOreNodesClient.isNode(var13.getBlockPos())) {
                  int var47 = FLPVOreNodesClient.secondsLeft(var13.getBlockPos());
                  hasActiveContextTarget = true;
                  var5 = Vec3.atCenterOf(var13.getBlockPos());
                  contextKeyText = "ПКМ";
                  boolean var16 = var0.player.getMainHandItem().getItem() instanceof PickaxeItem || var0.player.getMainHandItem().is(ItemTags.PICKAXES);
                  if (var47 > 0) {
                     contextActionText = "ЖИЛА ИСТОЩЕНА · " + (var47 >= 60 ? var47 / 60 + " МИН" : var47 + " С");
                     contextAccentColor = 8688547;
                  } else {
                     contextActionText = var16 ? "ДОБЫТЬ РУДУ" : "ДОБЫТЬ (НУЖНА КИРКА)";
                     contextAccentColor = 16765243;
                  }
               }
            }
         }

         if (isMaintenanceTarget && var0.player != null && var0.screen == null) {
            long var32 = var0.getWindow().getWindow();
            boolean var36 = InputConstants.isKeyDown(var32, 72);
            if (var36) {
               maintenanceProgress = Math.min(1.0F, maintenanceProgress + var4 * 0.016666668F);
               if (maintenanceProgress >= 1.0F) {
                  maintenanceProgress = 0.0F;
                  var0.player.displayClientMessage(Component.literal("§a✔ Техническое обслуживание завершено!"), true);
                  var0.level
                     .playLocalSound(
                        var0.player.getX(),
                        var0.player.getY(),
                        var0.player.getZ(),
                        SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.2F,
                        false
                     );
               }
            } else {
               maintenanceProgress = 0.0F;
            }
         } else {
            maintenanceProgress = 0.0F;
         }

         if (hasActiveContextTarget) {
            contextPromptAlpha = Math.min(1.0F, contextPromptAlpha + var4 * 0.2F);
         } else {
            contextPromptAlpha = Math.max(0.0F, contextPromptAlpha - var4 * 0.2F);
         }

         if (!(contextPromptAlpha <= 0.01F) && var5 != null) {
            Vec3 var33 = contextAnchorCrosshair ? null : projectWorldToScreen(var0, var5, var2, var3);
            int var34 = var2 / 2;
            int var37 = var3 / 2 + 28;
            if (var33 != null) {
               var34 = (int)Math.round(var33.x);
               var37 = (int)Math.round(var33.y);
               var34 = Math.max(80, Math.min(var2 - 80, var34));
               var37 = Math.max(30, Math.min(var3 - 30, var37));
            }

            if (var6 != null) {
               BodyCardHud.loot(var1, var0, var34, var37, contextPromptAlpha, var6);
            } else {
               Window var40 = var0.getWindow();
               double var42 = var40.getGuiScale();
               float var43 = Math.max(2.0F, (float)Math.round(var40.getHeight() / 440.0F));
               String var46 = contextKeyText.replace("[", "").replace("]", "");
               float var48 = 6.2F;
               FLPVPixelCanvas var49 = FLPVPixelCanvas.anchored(var1, 0, 0, 1, 1, var43);
               float var17 = var49.textWidth(var46, var48 - 0.4F) + 6.0F;
               float var18 = var49.textWidth(contextActionText, var48);
               float var19 = 11.0F;
               float var20 = 7.0F;
               int var21 = Math.round(var17 + 4.0F + var18 + var20 * 2.0F);
               int var22 = isMaintenanceTarget ? 30 : 20;
               int var23 = (int)Math.round(var34 * var42 - var21 * var43 / 2.0);
               int var24 = (int)Math.round(var37 * var42 - var22 * var43 / 2.0);
               FLPVPixelCanvas var25 = FLPVPixelCanvas.anchored(var1, var23, var24, var21, var22, var43);
               var25.alpha = contextPromptAlpha;
               int var26 = FLPVMilUi.kpkAccent(0xFF000000 | contextAccentColor & 16777215);
               var25.begin();
               FLPVFrameUi.raise(var25);

               try {
                  FLPVMilUi.plate(var25, 0.0F, 0.0F, var21, var22, 2, FLPVMilUi.TONE_PANEL);
                  float var27 = isMaintenanceTarget ? 4.0F : (var22 - var19) / 2.0F;
                  float var28 = FLPVMilUi.keyCap(var25, var20, var27, var19, var46, var48 - 0.4F, var26);
                  var25.text(contextActionText, var20 + var28 + 4.0F, var27, var19, var48, -3094857);
                  if (isMaintenanceTarget) {
                     FLPVMilUi.gauge(var25, var20, var22 - 11.0F, var21 - var20 * 2.0F, 5.0F, maintenanceProgress, var26, 4);
                  }
               } finally {
                  var25.end();
               }
            }
         }
      }
   }

   public static boolean ridingIvfVehicle(Minecraft var0) {
      return var0.player != null && IvfFleet.ridden(var0.player) != null;
   }

   @SubscribeEvent
   public static void onKeyInput(Key var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var0.getAction() == 1) {
         boolean var2 = var1.player.hasPermissions(2) || var1.player.getPermissionLevel() >= 2;
         if (!var2 && !thirdPersonAllowed(var1) && (var0.getKey() == 294 || var1.options.keyTogglePerspective.matches(var0.getKey(), var0.getScanCode()))) {
            var1.options.keyTogglePerspective.setDown(false);

            while (var1.options.keyTogglePerspective.consumeClick()) {
            }

            if (var1.options.getCameraType() != CameraType.FIRST_PERSON) {
               var1.options.setCameraType(CameraType.FIRST_PERSON);
            }
         }

         if (var0.getKey() == 70 || var1.options.keySwapOffhand.matches(var0.getKey(), var0.getScanCode())) {
            var1.options.keySwapOffhand.setDown(false);

            while (var1.options.keySwapOffhand.consumeClick()) {
            }
         }

         if (!var2 && !FLPVClientData.media && var0.getKey() == 290 && var1.options.hideGui) {
            var1.options.hideGui = false;
         }
      }

      if (var0.getAction() == 1) {
         int var7 = var0.getKey();
         if (var7 != 72 && (var7 != 82 || isHoldingGun(var1.player))) {
            if (var7 != 50 && var7 != 322 && var7 != 269) {
               if ((var7 == 51 || var7 == 323 || var7 == 261)
                  && FLPVClientData.teamLeaderElectionActive
                  && System.currentTimeMillis() < FLPVClientData.teamLeaderElectionEndMillis
                  && !FLPVClientData.leaderDismissedThisIntermission
                  && !FLPVClientData.hasLocalPlayerDeclinedLeader) {
                  FLPVClientData.hasLocalPlayerAcceptedLeader = false;
                  FLPVClientData.hasLocalPlayerDeclinedLeader = true;
                  FLPVClientData.leaderDismissedThisIntermission = true;
                  FLPVNetwork.CHANNEL.sendToServer(new TeamLeaderCandidatePacket(false));
               }
            } else if (FLPVClientData.teamLeaderElectionActive
               && System.currentTimeMillis() < FLPVClientData.teamLeaderElectionEndMillis
               && !FLPVClientData.leaderDismissedThisIntermission
               && !FLPVClientData.hasLocalPlayerAcceptedLeader) {
               FLPVClientData.hasLocalPlayerAcceptedLeader = true;
               FLPVClientData.hasLocalPlayerDeclinedLeader = false;
               FLPVClientData.leaderDismissedThisIntermission = true;
               FLPVNetwork.CHANNEL.sendToServer(new TeamLeaderCandidatePacket(true));
            }
         } else if (var1.screen == null && var1.player != null && var1.level != null && !FLPVKnockState.isKnocked(var1.player.getUUID())) {
            BodyAimClient.loot(var1);
         }
      }

      if (var1.player != null && FLPVClientData.isKnocked(var1.player.getUUID())) {
         int var8 = var0.getKey();
         if (var8 != 256 && var8 != 257 && var8 != 84 && var8 != 331) {
            for (KeyMapping var6 : var1.options.keyMappings) {
               if (var6.isActiveAndMatches(InputConstants.getKey(var8, var0.getScanCode()))) {
                  var6.setDown(false);

                  while (var6.consumeClick()) {
                  }
               }
            }
         }
      }
   }

   public static void showHotbar() {
      hotbarShowTicks = 60;
   }

   public static boolean isHoldingGun(Player var0) {
      if (var0 == null) {
         return false;
      } else {
         ItemStack var1 = var0.getMainHandItem();
         if (var1.isEmpty() || !(var1.getItem() instanceof IGun) && !var1.getItem().getClass().getName().contains("Gun")) {
            ItemStack var2 = var0.getOffhandItem();
            return !var2.isEmpty() && (var2.getItem() instanceof IGun || var2.getItem().getClass().getName().contains("Gun"));
         } else {
            return true;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onMouseButton(MouseButton var0) {
      showHotbar();
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && FLPVClientData.isKnocked(var1.player.getUUID())) {
         var0.setCanceled(true);
      } else if (var0 instanceof Pre
         && var0.getAction() == 1
         && var1.screen == null
         && var1.player != null
         && var1.options.keyAttack.matchesMouse(var0.getButton())
         && OpticItem.isLookingThroughBinoculars(var1.player)) {
         FLPVKeyMappings.placePing();
         var0.setCanceled(true);
      } else if (var0 instanceof Pre && var0.getAction() == 1 && var0.getButton() == 1 && dragCorpse(var1)) {
         var0.setCanceled(true);
      } else if (var0.getAction() == 1
         && var0.getButton() == 1
         && var1.screen == null
         && var1.player != null
         && var1.level != null
         && !FLPVKnockState.isKnocked(var1.player.getUUID())
         && !isHoldingGun(var1.player)
         && BodyAimClient.loot(var1)) {
         var0.setCanceled(true);
      } else if (FLPVBuildMode.active) {
         if (var0.getAction() == 1) {
            if (var0.getButton() == 0) {
               FLPVBuildMode.placeSelected();
            } else if (var0.getButton() == 1) {
               FLPVBuildMode.exit();
            }
         }

         var0.setCanceled(true);
      } else if (FLPVVehicleSpawnMode.active) {
         if (var0.getAction() == 1) {
            if (var0.getButton() == 0) {
               FLPVVehicleSpawnMode.requestSpawn();
            } else if (var0.getButton() == 1) {
               FLPVVehicleSpawnMode.exit();
            }
         }

         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onMouseScroll(MouseScrollingEvent var0) {
      showHotbar();
      if (FLPVBuildMode.active) {
         FLPVBuildMode.scroll(var0.getScrollDelta());
         var0.setCanceled(true);
      } else if (FLPVVehicleSpawnMode.active) {
         FLPVVehicleSpawnMode.scroll(var0.getScrollDelta());
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onInteractionKey(InteractionKeyMappingTriggered var0) {
      if (!FLPVBuildMode.active && !FLPVVehicleSpawnMode.active) {
         if (var0.isUseItem() && FLPVMaintenanceTerminalClient.tryUse()) {
            var0.setCanceled(true);
            var0.setSwingHand(false);
         }
      } else {
         var0.setCanceled(true);
         var0.setSwingHand(false);
      }
   }

   private static void drawKnockdownOverlay(Minecraft var0, GuiGraphics var1, int var2) {
      int var3 = var0.getWindow().getGuiScaledHeight();
      int var4 = var2 / 2;
      int var5 = var3 / 2;
      long var6 = System.currentTimeMillis() - soundStartTime - 500L;
      if (var6 < 0L) {
         var6 = 0L;
      }

      long var8 = var6 % 1120L;
      double var10 = 0.0;
      if (var8 >= 0L && var8 <= 240L) {
         double var68 = (var8 - 120L) / 120.0;
         var10 = 1.0 - var68 * var68;
      } else if (var8 >= 330L && var8 <= 570L) {
         double var12 = (var8 - 450L) / 120.0;
         var10 = 0.7 * (1.0 - var12 * var12);
      }

      int var69 = (int)(21.0 + 53.0 * var10);
      int var13 = var69 << 24 | 7995392;
      var1.fill(0, 0, var2, var3, var13);
      String var14 = "✚ ВЫ ВЫВЕДЕНЫ ИЗ СТРОЯ ✚";
      int var15 = var0.font.width(var14);
      int var16 = var15 + 24;
      byte var17 = 20;
      int var18 = var4 - var16 / 2;
      int var19 = var5 - 100;
      var1.fill(var18 - 1, var19 - 1, var18 + var16 + 1, var19 + var17 + 1, 1140850688);
      var1.fill(var18, var19, var18 + var16, var19 + var17, -535165691);
      FLPVUi.outline(var1, var18, var19, var16, var17, 1157562368);
      int var20 = var19 + (var17 - 9) / 2;
      FLPVUi.text(var1, var0.font, var14, var4 - var15 / 2, var20, -52429);
      long var21 = FLPVClientData.getBleedoutEndMs(var0.player.getUUID());
      long var23 = var21 - System.currentTimeMillis();
      double var25 = Math.max(0.0, var23 / 1000.0);
      String var27 = "ДО ИСТЕЧЕНИЯ КРОВИ:";
      int var28 = var0.font.width(var27);
      int var29 = var5 - 65;
      FLPVUi.text(var1, var0.font, var27, var4 - var28 / 2, var29, -1);
      String var30 = String.format("%dс", (int)Math.ceil(var25));
      PoseStack var31 = var1.pose();
      var31.pushPose();
      float var32 = 2.0F;
      int var33 = (int)(var0.font.width(var30) * var32);
      var31.translate(var4 - var33 / 2.0F, var5 - 50, 0.0F);
      var31.scale(var32, var32, 1.0F);
      FLPVUi.text(var1, var0.font, var30, 0, 0, -52429);
      var31.popPose();
      short var34 = 200;
      byte var35 = 8;
      int var36 = var4 - var34 / 2;
      int var37 = var5 - 20;
      String var38 = "♥";
      int var39 = var0.font.width(var38);
      FLPVUi.text(var1, var0.font, var38, var36 - var39 - 6, var37 - 1, -52429);
      var1.fill(var36 - 1, var37 - 1, var36 + var34 + 1, var37 + var35 + 1, -15724528);
      var1.fill(var36, var37, var36 + var34, var37 + var35, -14547707);
      double var40 = Math.min(1.0, Math.max(0.0, var23 / 40000.0));
      int var42 = (int)(var34 * var40);
      if (var42 > 0) {
         var1.fill(var36, var37, var36 + var42, var37 + var35, -52429);
      }

      FLPVUi.outline(var1, var36 - 1, var37 - 1, var34 + 2, var35 + 2, 1442840575);
      short var43 = 190;
      byte var44 = 46;
      int var45 = var4 - var43 / 2;
      int var46 = var5 + 10;
      var1.fill(var45 - 1, var46 - 1, var45 + var43 + 1, var46 + var44 + 1, 1140850688);
      var1.fill(var45, var46, var45 + var43, var46 + var44, -803924715);
      FLPVUi.outline(var1, var45, var46, var43, var44, 587202559);
      int var47 = var45 + 10;
      int var48 = var46 + (var44 - 20) / 2;
      drawMouseIcon(var1, var47, var48);
      int var49 = var45 + 32;
      int var50 = var46 + 6;
      FLPVUi.text(var1, var0.font, "САМОУБИЙСТВО", var49, var50, -1);
      FLPVUi.text(var1, var0.font, "УДЕРЖИВАЙТЕ ЛКМ 10 СЕКУНД", var49, var50 + 10, -1431655702);
      short var51 = 140;
      byte var52 = 4;
      int var54 = var50 + 22;
      var1.fill(var49, var54, var49 + var51, var54 + var52, -13421773);
      int var55 = Math.min(var51, (int)(holdLmbTicks / 200.0 * var51));
      if (var55 > 0) {
         var1.fill(var49, var54, var49 + var55, var54 + var52, -52429);
      }

      String var56 = String.format("%.1f / 10.0с", Math.min(10.0F, holdLmbTicks / 20.0F));
      FLPVUi.text(var1, var0.font, var56, var49, var50 + 29, -7829368);
      LeaderInfo var57 = null;
      double var58 = Double.MAX_VALUE;

      for (LeaderInfo var61 : FLPVClientData.teammates()) {
         if (!var61.uuid().equals(var0.player.getUUID()) && var61.alive() && !FLPVClientData.isKnocked(var61.uuid())) {
            double var62 = var61.x() - var0.player.getX();
            double var64 = var61.z() - var0.player.getZ();
            double var66 = Math.sqrt(var62 * var62 + var64 * var64);
            if (var66 < var58) {
               var58 = var66;
               var57 = var61;
            }
         }
      }

      String var70;
      if (var57 != null) {
         var70 = FLPVAdminTagsClient.admin()
            ? "ближайший союзник: " + var57.name() + " (" + Math.round(var58) + "м)"
            : "ближайший союзник: " + Math.round(var58) + "м";
      } else {
         var70 = "ближайший союзник: отсутствует";
      }

      int var71 = var0.font.width(var70);
      FLPVUi.text(var1, var0.font, var70, var4 - var71 / 2, var5 + 70, -3355444);
      if (FLPVClientData.revivingPlayerName != null && !FLPVClientData.revivingPlayerName.isEmpty()) {
         String var72 = FLPVAdminTagsClient.admin() ? "ВАС ПОДНИМАЕТ: " + FLPVClientData.revivingPlayerName.toUpperCase() : "ВАС ПОДНИМАЕТ СОЮЗНИК";
         int var63 = var0.font.width(var72);
         FLPVUi.text(var1, var0.font, var72, var4 - var63 / 2, var5 + 85, -11141291);
      }
   }

   private static void drawMouseIcon(GuiGraphics var0, int var1, int var2) {
      var0.fill(var1 + 2, var2, var1 + 10, var2 + 1, -1);
      var0.fill(var1 + 1, var2 + 1, var1 + 11, var2 + 2, -1);
      var0.fill(var1, var2 + 2, var1 + 12, var2 + 18, -1);
      var0.fill(var1 + 1, var2 + 18, var1 + 11, var2 + 19, -1);
      var0.fill(var1 + 2, var2 + 19, var1 + 10, var2 + 20, -1);
      var0.fill(var1 + 1, var2 + 2, var1 + 11, var2 + 18, -15724528);
      var0.fill(var1 + 5, var2 + 2, var1 + 6, var2 + 8, -1);
      var0.fill(var1 + 1, var2 + 8, var1 + 11, var2 + 9, -1);
      var0.fill(var1 + 1, var2 + 2, var1 + 5, var2 + 8, -52429);
   }

   private static void drawReviveProgressOverlay(Minecraft var0, GuiGraphics var1, int var2) {
      int var3 = var0.getWindow().getGuiScaledHeight();
      int var4 = var2 / 2;
      int var5 = var3 / 2;
      String var6 = "✚ ПОДНИМАЕТЕ ТИММЕЙТА ✚";
      int var7 = var0.font.width(var6);
      int var8 = var7 + 24;
      byte var9 = 20;
      int var10 = var4 - var8 / 2;
      int var11 = var5 - 100;
      var1.fill(var10 - 1, var11 - 1, var10 + var8 + 1, var11 + var9 + 1, 1140850688);
      var1.fill(var10, var11, var10 + var8, var11 + var9, -803920619);
      FLPVUi.outline(var1, var10, var11, var8, var9, 1140915968);
      int var12 = var11 + (var9 - 9) / 2;
      FLPVUi.text(var1, var0.font, "✚ ", var10 + 8, var12, -16711936);
      FLPVUi.text(var1, var0.font, "ПОДНИМАЕТЕ ТИММЕЙТА", var10 + 8 + var0.font.width("✚ "), var12, -1);
      FLPVUi.text(var1, var0.font, " ✚", var10 + var8 - 8 - var0.font.width(" ✚"), var12, -16711936);
      short var13 = 220;
      byte var14 = 16;
      int var15 = var4 - var13 / 2;
      int var16 = var5 - 70;
      var1.fill(var15 - 1, var16 - 1, var15 + var13 + 1, var16 + var14 + 1, -16777216);
      var1.fill(var15, var16, var15 + var13, var16 + var14, -2013265920);
      double var17 = Math.min(1.0, Math.max(0.0, reviveProgressTicks / 200.0));
      int var19 = (int)(var13 * var17);
      if (var19 > 0) {
         var1.fill(var15, var16, var15 + var19, var16 + var14, -14505438);
      }

      FLPVUi.outline(var1, var15 - 1, var16 - 1, var13 + 2, var14 + 2, 1442840575);
      double var20 = reviveProgressTicks / 20.0;
      String var22 = String.format("%.1fс", var20);
      int var23 = var0.font.width(var22);
      FLPVUi.text(var1, var0.font, var22, var4 - var23 / 2, var16 + (var14 - 9) / 2, -1);
      String var24 = "УДЕРЖИВАЙТЕ ПКМ";
      int var25 = var0.font.width(var24);
      FLPVUi.text(var1, var0.font, var24, var4 - var25 / 2, var16 + var14 + 8, -171);
   }

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && var1.screen == null) {
         Entity var2 = findTargetCorpse(var1, 1.0F, 3.0);
         if (var2 != null) {
            triggerLootCorpse(var1, var2);
            var0.setCanceled(true);
            var0.setUseBlock(Result.DENY);
            var0.setUseItem(Result.DENY);
            return;
         }
      }

      ItemStack var5 = var0.getItemStack();
      if (!var5.isEmpty()) {
         if (isMortarItem(var5)) {
         }

         ResourceLocation var3 = ForgeRegistries.ITEMS.getKey(var5.getItem());
         if (var3 != null) {
            String var4 = var3.getNamespace();
            if ("mts".equals(var4)
               || "explosives".equals(var4)
               || "flpv".equals(var4)
               || "qmp_s".equals(var4)
               || "qmp_d".equals(var4)
               || "maxstuff".equals(var4)
               || "mtsofficialpack".equals(var4)) {
               var0.setUseItem(Result.ALLOW);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRightClickItem(RightClickItem var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && var1.screen == null) {
         Entity var2 = findTargetCorpse(var1, 1.0F, 3.0);
         if (var2 != null) {
            triggerLootCorpse(var1, var2);
            var0.setCanceled(true);
            return;
         }
      }

      ItemStack var3 = var0.getItemStack();
      if (!var3.isEmpty() && isMortarItem(var3)) {
      }
   }

   @SubscribeEvent
   public static void onLeftClickBlock(LeftClickBlock var0) {
      if (var0.getLevel().getBlockState(var0.getPos()).is((net.minecraft.world.level.block.Block)FLPVBlocks.BUILD_COLLISION.get())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLeftClickEmpty(LeftClickEmpty var0) {
   }

   public static float staminaShare() {
      return (float)Mth.clamp(flpvStamina / 80.0, 0.0, 1.0);
   }

   public static double testStamina() {
      return flpvStamina;
   }

   public static void testForceSprint(boolean var0) {
      flpvForceSprint = var0;
   }

   public static boolean hungry(Player var0) {
      return var0 != null && var0.getFoodData().getFoodLevel() <= 3;
   }

   private static boolean flpvTickParCoolStamina(LocalPlayer var0) {
      Object var1 = FLPVParCoolStamina.of(var0);
      if (var1 == null) {
         return false;
      } else {
         double var2 = FLPVParCoolStamina.full(var1);
         if (var2 <= 0.0) {
            return false;
         } else {
            double var4 = FLPVParCoolStamina.value(var1);
            if (hungry(var0) && flpvLastParCoolStamina >= 0.0 && var4 > flpvLastParCoolStamina) {
               FLPVParCoolStamina.spend(var1, (var4 - flpvLastParCoolStamina) / var2);
            }

            if ((var0.isSprinting() || flpvForceSprint) && !flpvExhausted) {
               FLPVParCoolStamina.spend(var1, 0.0013 * FLPVMedicalDebuffs.getStaminaDrainMultiplier(var0));
            }

            double var6 = FLPVParCoolStamina.value(var1);
            flpvLastParCoolStamina = var6;
            flpvStamina = var6 / var2 * 80.0;
            if (var6 <= 0.0) {
               flpvExhausted = true;
            } else if (flpvExhausted && flpvStamina >= 24.0) {
               flpvExhausted = false;
            }

            if (flpvExhausted) {
               if (var0.isSprinting()) {
                  var0.setSprinting(false);
               }

               Minecraft var8 = Minecraft.getInstance();
               if (var8.options != null && var8.options.keySprint != null) {
                  var8.options.keySprint.setDown(false);
               }
            }

            return true;
         }
      }
   }

   private static void flpvTickStamina(LocalPlayer var0) {
      if (!var0.isCreative() && !var0.isSpectator()) {
         if (flpvTickParCoolStamina(var0)) {
            return;
         }

         if (var0.isSprinting() && !flpvExhausted) {
            double var1 = 0.12 * FLPVMedicalDebuffs.getStaminaDrainMultiplier(var0);
            flpvStamina = Math.max(0.0, flpvStamina - var1);
            flpvStaminaRegenCd = FLPVMedicalDebuffs.isBodyDamaged(var0) ? 14 : 10;
         } else if (flpvStaminaRegenCd > 0) {
            flpvStaminaRegenCd--;
         } else if (flpvStamina < 80.0 && !hungry(var0)) {
            flpvStamina = Math.min(80.0, flpvStamina + 0.18);
         }

         if (flpvStamina <= 0.0) {
            flpvExhausted = true;
         } else if (flpvExhausted && flpvStamina >= 24.0) {
            flpvExhausted = false;
         }

         if (flpvExhausted) {
            if (var0.isSprinting()) {
               var0.setSprinting(false);
            }

            Minecraft var3 = Minecraft.getInstance();
            if (var3.options != null && var3.options.keySprint != null) {
               var3.options.keySprint.setDown(false);
            }
         }
      } else {
         flpvStamina = 80.0;
         flpvExhausted = false;
      }
   }

   @SubscribeEvent
   public static void onLivingJump(LivingJumpEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0.getEntity() == var1.player && var1.player != null && !var1.player.isCreative() && !var1.player.isSpectator()) {
         Object var2 = FLPVParCoolStamina.of(var1.player);
         if (var2 != null) {
            FLPVParCoolStamina.spend(var2, 0.035);
            return;
         }

         flpvStamina = Math.max(0.0, flpvStamina - 6.666666666666667);
         flpvStaminaRegenCd = 10;
         if (flpvStamina <= 0.0) {
            flpvExhausted = true;
         }
      }
   }

   private static double getPlayerStamina(Player var0) {
      return flpvStamina;
   }

   private static int lerpColor(int var0, int var1, float var2) {
      var2 = Math.max(0.0F, Math.min(1.0F, var2));
      int var3 = var0 >>> 24 & 0xFF;
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      int var6 = var0 & 0xFF;
      int var7 = var1 >>> 24 & 0xFF;
      int var8 = var1 >> 16 & 0xFF;
      int var9 = var1 >> 8 & 0xFF;
      int var10 = var1 & 0xFF;
      int var11 = Math.round(var3 + (var7 - var3) * var2);
      int var12 = Math.round(var4 + (var8 - var4) * var2);
      int var13 = Math.round(var5 + (var9 - var5) * var2);
      int var14 = Math.round(var6 + (var10 - var6) * var2);
      return var11 << 24 | var12 << 16 | var13 << 8 | var14;
   }

   private static void drawStaminaBar(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (var0.player != null) {
         double var5 = getPlayerStamina(var0.player);
         if (!(var5 < 0.0)) {
            ModernHudRenderer.renderStamina(var0, var1, var5, var0.player.isSprinting(), getHotbarHudLift(var4));
         }
      }
   }

   private static int getHotbarHudLift(float var0) {
      float var1 = prevHotbarAnimProgress + (hotbarAnimProgress - prevHotbarAnimProgress) * var0;
      var1 = Math.max(0.0F, Math.min(1.0F, var1));
      float var2 = 1.0F - (float)Math.pow(1.0F - var1, 5.0);
      return Math.round(var2 * 28.0F);
   }

   @SubscribeEvent
   public static void onScreenRenderPre(net.minecraftforge.client.event.ScreenEvent.Render.Pre var0) {
      Screen var1 = var0.getScreen();
      if (var1 != null) {
         boolean var2 = FLPVLoadingScreenRenderer.renderCustomScreen(var1, var0.getGuiGraphics(), var0.getMouseX(), var0.getMouseY(), var0.getPartialTick());
         if (var2) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onScreenMouseClickedPre(net.minecraftforge.client.event.ScreenEvent.MouseButtonPressed.Pre var0) {
      Screen var1 = var0.getScreen();
      if (var1 != null) {
         boolean var2 = FLPVLoadingScreenRenderer.handleMouseClick(var1, var0.getMouseX(), var0.getMouseY(), var0.getButton());
         if (var2) {
            var0.setCanceled(true);
         }
      }
   }

   private static void drawLeaderOrderNotification(Minecraft var0, GuiGraphics var1, int var2) {
      boolean var3 = FLPVClientData.orderNotificationTimer > 0;
      orderNotificationAlpha = Mth.lerp(0.15F, orderNotificationAlpha, var3 ? 1.0F : 0.0F);
      if (!(orderNotificationAlpha <= 0.005F)) {
         float var4 = orderNotificationAlpha;
         int var5 = (int)(255.0F * var4) << 24;
         String var6 = FLPVClientData.activeLeaderOrderAction.equalsIgnoreCase("attack") ? "Атаковать" : "Защитить";
         char var7 = Character.toUpperCase(FLPVClientData.activeLeaderOrderPoint);
         String var8 = "Командир поставил цель: " + var6 + " точку " + var7;
         FLPVFont var9 = FLPVFont.get(14.0F);
         float var10 = var9.getWidth(var8);
         float var11 = (var2 - var10) / 2.0F;
         byte var12 = 68;
         int var13 = FLPVClientData.activeLeaderOrderAction.equalsIgnoreCase("attack") ? var5 | 16733525 : var5 | 5614335;
         PoseStack var14 = var1.pose();
         var14.pushPose();
         var9.draw(var14, var8, var11 + 1.0F, var12 + 1.0F, (int)(204.0F * var4) << 24);
         var9.draw(var14, var8, var11, var12, var13);
         var14.popPose();
      }
   }

   private static String getPhoneticPointName(char var0) {
      return switch (Character.toUpperCase(var0)) {
         case 'A' -> "ALPHA";
         case 'B' -> "BRAVO";
         case 'C' -> "CHARLIE";
         case 'D' -> "DELTA";
         case 'E' -> "ECHO";
         case 'F' -> "FOXTROT";
         case 'G' -> "GOLF";
         case 'H' -> "HOTEL";
         case 'I' -> "INDIA";
         case 'J' -> "JULIETT";
         case 'K' -> "KILO";
         case 'L' -> "LIMA";
         case 'M' -> "MIKE";
         case 'N' -> "NOVEMBER";
         case 'O' -> "OSCAR";
         case 'P' -> "PAPA";
         case 'Q' -> "QUEBEC";
         case 'R' -> "ROMEO";
         case 'S' -> "SIERRA";
         case 'T' -> "TANGO";
         case 'U' -> "UNIFORM";
         case 'V' -> "VICTOR";
         case 'W' -> "WHISKEY";
         case 'X' -> "X-RAY";
         case 'Y' -> "YANKEE";
         case 'Z' -> "ZULU";
         default -> String.valueOf(var0);
      };
   }

   private static FLPVClientForgeEvents.PlayerZoneInfo getPlayerZoneInfo(Minecraft var0) {
      if (var0.player == null) {
         return null;
      } else {
         double var1 = var0.player.getX();
         double var3 = var0.player.getZ();

         for (MapBase var6 : FLPVClientData.bases()) {
            if (var1 >= var6.minX() && var1 <= var6.maxX() && var3 >= var6.minZ() && var3 <= var6.maxZ()) {
               String var7 = var6.team() == MapBase.Team.RED ? "КРАСНЫХ" : "СИНИХ";
               return new FLPVClientForgeEvents.PlayerZoneInfo("BASE_" + (var6.team() == MapBase.Team.RED ? "RED" : "BLUE"), "БАЗА " + var7);
            }
         }

         for (CapturePoint var13 : FLPVClientData.points()) {
            double var14 = var1 - var13.x();
            double var9 = var3 - var13.z();
            if (var14 * var14 + var9 * var9 <= var13.radius() * var13.radius()) {
               String var11 = "ТОЧКА " + getPhoneticPointName(var13.letter());
               return new FLPVClientForgeEvents.PlayerZoneInfo("P_" + Character.toUpperCase(var13.letter()), var11);
            }
         }

         return null;
      }
   }

   private static void drawLocationSuppliesPanel(Minecraft var0, GuiGraphics var1, int var2, int var3) {
   }

   public static boolean isMortarItem(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         if (var1 != null) {
            String var2 = var1.toString().toLowerCase(Locale.ROOT);
            String var3 = var1.getPath().toLowerCase(Locale.ROOT);
            if (var2.contains("2b14") || var2.contains("mortar") || var3.contains("2b14") || var3.contains("mortar")) {
               return true;
            }
         }

         String var4 = var0.getHoverName().getString().toLowerCase(Locale.ROOT);
         return var4.contains("миномет") || var4.contains("миномёт") || var4.contains("2б14") || var4.contains("2b14") || var4.contains("mortar");
      } else {
         return false;
      }
   }

   private static void tickMortarAction(Minecraft var0) {
      if (var0.player != null && var0.level != null) {
         ItemStack var1 = var0.player.getMainHandItem();
         boolean var2 = isMortarItem(var1);
         boolean var3 = GLFW.glfwGetMouseButton(var0.getWindow().getWindow(), 1) == 1;
         boolean var4 = var0.gameMode != null
            && (var0.gameMode.getPlayerMode() == GameType.ADVENTURE || var0.gameMode.getPlayerMode() == GameType.SURVIVAL || var0.player.isCreative());
         if (var2 && var3 && var4 && var0.screen == null) {
            Vec3 var5 = var0.player.getEyePosition(1.0F);
            Vec3 var6 = var0.player.getViewVector(1.0F);
            Vec3 var7 = var5.add(var6.scale(5.0));
            BlockHitResult var8 = var0.level.clip(new ClipContext(var5, var7, Block.COLLIDER, Fluid.NONE, var0.player));
            if (var8.getType() == Type.BLOCK && var8.getDirection() == Direction.UP) {
               if (mortarDeployHoldStart == 0L) {
                  mortarDeployHoldStart = System.currentTimeMillis();
               }

               long var9 = System.currentTimeMillis() - mortarDeployHoldStart;
               mortarDeployProgress = Math.min(1.0F, (float)var9 / 2500.0F);
               if (var9 >= 2500L) {
                  mortarDeployHoldStart = 0L;
                  mortarDeployProgress = 0.0F;
                  BlockPos var11 = var8.getBlockPos();
                  double var12 = var11.getX() + 0.5;
                  double var14 = var11.getY() + 1.0;
                  double var16 = var11.getZ() + 0.5;
                  float var18 = var0.player.getYRot();
                  FLPVNetwork.CHANNEL.sendToServer(new MortarActionPacket(MortarActionPacket.Action.DEPLOY_FINISH, var12, var14, var16, var18, null));
                  var0.player.playSound(SoundEvents.ANVIL_USE, 1.0F, 1.0F);
               }
            } else {
               mortarDeployHoldStart = 0L;
               mortarDeployProgress = 0.0F;
            }
         } else {
            mortarDeployHoldStart = 0L;
            mortarDeployProgress = 0.0F;
         }
      } else {
         mortarDeployHoldStart = 0L;
         mortarDeployProgress = 0.0F;
      }
   }

   private static void drawSlidingCommanderOrderWidget(Minecraft var0, GuiGraphics var1, int var2, int var3) {
      if (var0.screen == null) {
         long var4 = 30000L;
         long var6 = System.currentTimeMillis() - FLPVClientData.orderSetTimeMs;
         if (var6 >= 0L && var6 <= var4) {
            FLPVClientData.TargetOrder var8 = FLPVClientData.getEffectiveOrder();
            if (var8 != null && !var8.action().equalsIgnoreCase("none") && var8.pointLetter() != 0) {
               float var9;
               if (var6 < 600L) {
                  float var10 = (float)var6 / 600.0F;
                  var9 = var10 * var10 * (3.0F - 2.0F * var10);
               } else if (var6 > 29400L) {
                  float var26 = (float)(30000L - var6) / 600.0F;
                  var9 = var26 * var26 * (3.0F - 2.0F * var26);
               } else {
                  var9 = 1.0F;
               }

               byte var27 = 108;
               byte var11 = 23;
               int var12 = var2 - var27 - 6;
               int var13 = var2 + 10;
               int var14 = (int)(var13 + (var12 - var13) * var9);
               byte var15 = 48;
               int var16 = Math.max(0, Math.min(240, (int)(240.0F * var9)));
               boolean var17 = var8.action().equalsIgnoreCase("attack");
               int var18 = var17 ? -1096636 : -14498466;
               int var19 = var16 << 24 | 657932;
               int var20 = var16 << 24 | var18 & 16777215;
               var1.fill(var14, var15, var14 + var27, var15 + var11, var19);
               FLPVMenusDesign.drawOutline(var1, var14, var15, var27, var11, 1, var20);
               ResourceLocation var21 = new ResourceLocation("flpv", "minecraft_ten_two");
               String var22 = var17 ? "АТАКОВАТЬ" : "ЗАЩИЩАТЬ";
               String var23 = "ТОЧКУ: " + var8.pointLetter();
               MutableComponent var24 = Component.literal(var22).withStyle(var1x -> var1x.withFont(var21));
               MutableComponent var25 = Component.literal(var23).withStyle(var1x -> var1x.withFont(var21));
               var1.pose().pushPose();
               var1.pose().translate(var14 + 6, var15 + 3, 0.0F);
               var1.pose().scale(0.85F, 0.85F, 1.0F);
               var1.drawString(var0.font, var24, 0, 0, var16 << 24 | var18 & 16777215, false);
               var1.drawString(var0.font, var25, 0, 11, var16 << 24 | 13421772, false);
               var1.pose().popPose();
            }
         }
      }
   }

   public static void startLeaderSalute() {
   }

   private static void drawMortarActionTimer(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (var0.player != null && !(mortarDeployProgress <= 0.0F)) {
         int var5 = var2 / 2;
         int var6 = var3 / 2 + 50;
         short var7 = 160;
         byte var8 = 10;
         int var9 = var5 - var7 / 2;
         var1.fill(var9 - 4, var6 - 18, var9 + var7 + 4, var6 + var8 + 16, -586412784);
         FLPVMenusDesign.drawOutline(var1, var9 - 4, var6 - 18, var7 + 8, var8 + 34, 1, -13922336);
         String var11 = "УСТАНОВКА МИНОМЁТА 2Б14";
         int var12 = var0.font.width(var11);
         var1.drawString(var0.font, var11, var5 - var12 / 2, var6 - 14, -1, false);
         var1.fill(var9, var6, var9 + var7, var6 + var8, -15066594);
         int var13 = (int)(var7 * mortarDeployProgress);
         if (var13 > 0) {
            var1.fill(var9, var6, var9 + var13, var6 + var8, -13721346);
         }

         String var14 = String.format(Locale.ROOT, "УДЕРЖИВАЙТЕ ПКМ (%d%%)", (int)(mortarDeployProgress * 100.0F));
         int var15 = var0.font.width(var14);
         var1.drawString(var0.font, var14, var5 - var15 / 2, var6 + var8 + 4, -5592406, false);
      }
   }

   @SubscribeEvent
   public static void onPlaySound(PlaySoundEvent var0) {
      if (var0.getSound() != null && var0.getSound().getLocation() != null) {
         String var1 = var0.getSound().getLocation().getPath().toLowerCase();
         if (var1.startsWith("ambient.cave") || var1.startsWith("ambient/cave") || var1.equals("ambient.cave")) {
            var0.setSound(null);
         }
      }
   }

   public static enum MortarActionType {
      DEPLOY,
      PACK;
   }

   public static class PlayerZoneInfo {
      public final String key;
      public final String name;

      public PlayerZoneInfo(String var1, String var2) {
         this.key = var1;
         this.name = var2;
      }
   }
}
