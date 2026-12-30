package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.FLPVSoundEvents;
import com.flpv.WalkieTalkieUtil;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVBubbles;
import com.flpv.atmo.FLPVRain;
import com.flpv.block.FLPVBlocks;
import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.client.map.FLPVVehicleCategory;
import com.flpv.compat.FLPVUralSupplyManager;
import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.compat.MtsProjectileCompat;
import com.flpv.compat.MtsVehicleSpawnCompat;
import com.flpv.config.FLPVConfig;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSettings;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.data.PromotionData;
import com.flpv.data.StructureCollisionWorld;
import com.flpv.data.SupplyPoint;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.diag.FLPVDiag;
import com.flpv.donate.FLPVDonate;
import com.flpv.donate.FLPVGearKeep;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVEconomyCommands;
import com.flpv.economy.FLPVEconomyWipe;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.economy.FLPVMineManager;
import com.flpv.economy.FLPVPriceBook;
import com.flpv.economy.FLPVRefillCrates;
import com.flpv.economy.FLPVResearchCommands;
import com.flpv.economy.FLPVShadedWar;
import com.flpv.economy.FLPVSkladChests;
import com.flpv.economy.FLPVTrophies;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.faction.FLPVRoster;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.hangar.FLPVGarageCommands;
import com.flpv.hangar.FLPVHangar;
import com.flpv.haul.FLPVCrateZone;
import com.flpv.haul.FLPVHaulCommands;
import com.flpv.haul.FLPVLoaderJob;
import com.flpv.haul.FLPVTrucker;
import com.flpv.heads.FLPVHeads;
import com.flpv.housing.FLPVHomeSpawn;
import com.flpv.housing.FLPVHousing;
import com.flpv.industry.FLPVBridges;
import com.flpv.industry.FLPVDroneBlast;
import com.flpv.industry.FLPVFactoryCobwebs;
import com.flpv.industry.FLPVFactoryScaffolds;
import com.flpv.industry.FLPVIndustry;
import com.flpv.industry.FLPVIndustryCommands;
import com.flpv.kit.KitArmorItem;
import com.flpv.knock.FLPVKnockState;
import com.flpv.knock.FLPVVehicleLastStand;
import com.flpv.kpz.FLPVExecution;
import com.flpv.kpz.FLPVKpz;
import com.flpv.leaderboard.FLPVDailyTop;
import com.flpv.loadout.FLPVLoadoutManager;
import com.flpv.lumber.FLPVLumber;
import com.flpv.medical.FLPVBodyDamageSystem;
import com.flpv.network.BasesSyncPacket;
import com.flpv.network.FLPVAuthStatusPacket;
import com.flpv.network.FLPVDebugHitboxesPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVSupplySyncPacket;
import com.flpv.network.FLPVTpsSyncPacket;
import com.flpv.network.FLPVVehiclesSyncPacket;
import com.flpv.network.KnockSyncPacket;
import com.flpv.network.LeaderInfo;
import com.flpv.network.LineRemovePacket;
import com.flpv.network.MarkerAddPacket;
import com.flpv.network.MarkerRemovePacket;
import com.flpv.network.MarkersSyncPacket;
import com.flpv.network.RespawnCooldownSyncPacket;
import com.flpv.network.ReviveSyncPacket;
import com.flpv.network.SquadLeadersSyncPacket;
import com.flpv.network.TeammatesSyncPacket;
import com.flpv.org.FLPVOrgCommands;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcPoints;
import com.flpv.org.FLPVPmcZones;
import com.flpv.pvd.CrateYard;
import com.flpv.pvd.FLPVPvdPosts;
import com.flpv.pvp.FLPVPvp;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.schematic.FLPVSchematicCommands;
import com.flpv.server.admin.FLPVAdminManager;
import com.flpv.server.admin.FLPVIdentityLog;
import com.flpv.server.admin.FLPVInvsee;
import com.flpv.server.combat.FLPVBackpackKeep;
import com.flpv.server.combat.FLPVCombatDamagePipeline;
import com.flpv.server.combat.FLPVDeathCause;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.combat.FLPVPvpMode;
import com.flpv.server.combat.PvPManager;
import com.flpv.server.command.ScreenshotCommand;
import com.flpv.server.interaction.FLPVDummyManager;
import com.flpv.server.interaction.FLPVRecruiterSessions;
import com.flpv.server.interaction.FLPVServerInteractionHandler;
import com.flpv.server.interaction.FLPVServerTradeManager;
import com.flpv.server.network.ServerNetworkHelper;
import com.flpv.server.network.ServerPacketHandler;
import com.flpv.server.voicechat.ServerVoiceChatHandler;
import com.flpv.siren.SirenAdventure;
import com.flpv.supplier.FLPVSupplier;
import com.flpv.ugon.FLPVUgonkaCommands;
import com.flpv.util.FLPVPlayerText;
import com.flpv.util.FLPVUtils;
import com.flpv.weed.WeedAdventure;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.datafixers.util.Either;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.raiiiden.ragdollifiedpc.server.PendingCorpseStore;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.api.item.IGun;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.awt.image.DirectColorModel;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import mcinterface1201.BuilderEntityLinkedSeat;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityBullet;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.mcinterface.IWrapperNBT;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.TabListNameFormat;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.event.level.ChunkWatchEvent.Watch;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.apache.logging.log4j.LogManager;

public final class FLPVServerEvents {
   private static long lastPrune = 0L;
   private static int tpsSyncTickCounter = 0;
   private static final Map<UUID, FLPVServerEvents.LockedPos> spectatorLocks = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVServerEvents.DeferredBase> DEFERRED_BASE = new ConcurrentHashMap<>();
   public static final int CORPSE_WAIT_MIN_TICKS = 30;
   public static final int CORPSE_WAIT_MAX_TICKS = 260;
   public static final long AUTO_BASE_AFTER_MS = 0L;
   public static final long AUTO_BASE_RETRY_MS = 60000L;
   public static final long DEAD_RESPAWN_MS = 8000L;
   private static final Map<UUID, Long> DEAD_SINCE = new ConcurrentHashMap<>();
   public static final long STUCK_SPECTATOR_MS = 60000L;
   public static final long STUCK_AFTER_LOGIN_MS = 5000L;
   private static final Map<UUID, Long> STUCK_SINCE = new ConcurrentHashMap<>();
   public static final String PLAY_MODE_KEY = "flpv_play_mode";
   private static final Map<UUID, ArrayDeque<Long>> RECENT_DEATHS = new ConcurrentHashMap<>();
   public static final long RECENT_DEATHS_MS = 600000L;
   public static final int RESPAWN_MIN_SECONDS = 30;
   public static final int RESPAWN_STEP_SECONDS = 0;
   public static final int RESPAWN_MAX_SECONDS = 30;
   public static final double SMALLER_SIDE_RESPAWN = 1.5;
   private static final TicketType<ChunkPos> ARRIVAL = TicketType.create("flpv_respawn_arrival", Comparator.comparingLong(ChunkPos::toLong), 400);
   public static final Map<UUID, Long> LAST_COMBAT_TIMES = new ConcurrentHashMap<>();
   public static final Map<UUID, FLPVTeam> VEHICLE_TEAMS = new ConcurrentHashMap<>();
   public static final Map<UUID, Integer> TRANSPORTING_SECONDS = new ConcurrentHashMap<>();
   private static final Map<Character, Double> captureProgress = new ConcurrentHashMap<>();
   public static final Map<UUID, Long> RESPAWN_COOLDOWN_ENDS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> COMBAT_LOGOUT_TIMES = new ConcurrentHashMap<>();
   private static final long COMBAT_TIMEOUT_MS = 60000L;
   private static final long GRACE_PERIOD_MS = 45000L;
   public static final Map<UUID, UUID> lastAttackerMap = new ConcurrentHashMap<>();
   public static final Map<UUID, Boolean> lastAttackerWasMine = new ConcurrentHashMap<>();
   public static final Map<UUID, Boolean> lastAttackerWasVehicle = new ConcurrentHashMap<>();
   public static final Map<UUID, Long> lastAttackerAt = new ConcurrentHashMap<>();
   public static final long KILL_CREDIT_MS = 60000L;
   private static final Map<UUID, FLPVServerEvents.Downer> DOWNED_BY = new ConcurrentHashMap<>();
   public static final Map<UUID, GameType> preAuthGameModes = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<Character, Long>> lastLockedMessageTime = new ConcurrentHashMap<>();
   private static final Map<Character, CapturePoint.Owner> capturingTeamMap = new ConcurrentHashMap<>();
   private static int scoreAccumulatorSeconds = 0;
   private static FLPVServerEvents.GameState currentGameState = FLPVServerEvents.GameState.NONE;
   private static boolean matchEndProcessed = false;
   private static long timerEndMillis = 0L;
   private static long matchStartMillis = 0L;
   private static final ServerBossEvent RED_TICKET_BAR = new ServerBossEvent(Component.literal("КРАСНЫЕ"), BossBarColor.RED, BossBarOverlay.PROGRESS);
   private static final ServerBossEvent BLUE_TICKET_BAR = new ServerBossEvent(Component.literal("СИНИЕ"), BossBarColor.BLUE, BossBarOverlay.PROGRESS);
   public static final Map<UUID, Long> squadDeathTimers = new ConcurrentHashMap<>();
   public static final Map<UUID, Integer> PLAYTIME_TICKS = new ConcurrentHashMap<>();
   public static final Map<UUID, String> EQUIPPED_PATCHES = new ConcurrentHashMap<>();
   public static final Map<UUID, String> EQUIPPED_KNIVES = new ConcurrentHashMap<>();
   private static Item lrMelee;
   private static boolean lrMeleeLooked;
   private static final Map<Item, Boolean> PATCH_VEST = new ConcurrentHashMap<>();
   public static final Map<UUID, Long> knockedPlayers = new ConcurrentHashMap<>();
   public static final Map<UUID, Long> knockTime = new ConcurrentHashMap<>();
   public static final Map<UUID, UUID> activeRevivers = new ConcurrentHashMap<>();
   private static final Map<UUID, Object[]> reviveStarted = new ConcurrentHashMap<>();
   public static final long REVIVE_MIN_MILLIS = 9000L;
   public static boolean testInstantRevive;
   public static final Map<UUID, UUID> activeDraggers = new ConcurrentHashMap<>();
   private static final long SPAWN_PROTECTION_MS = 5000L;
   public static final Map<UUID, Long> spawnProtectionUntil = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> SUICIDE_HOLD_START = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> SUICIDE_LAST_TICK = new ConcurrentHashMap<>();
   private static final SuggestionProvider<CommandSourceStack> LETTER_SUGGESTIONS = (var0, var1) -> {
      ArrayList var2 = new ArrayList();

      for (CapturePoint var4 : FLPVServerPoints.all()) {
         var2.add(String.valueOf(var4.letter()));
      }

      return SharedSuggestionProvider.suggest(var2, var1);
   };
   private static final SuggestionProvider<CommandSourceStack> BASE_TEAM_SUGGESTIONS = (var0, var1) -> SharedSuggestionProvider.suggest(
      new String[]{"red", "blue"}, var1
   );
   private static final SuggestionProvider<CommandSourceStack> BASE_SLOT_SUGGESTIONS = (var0, var1) -> SharedSuggestionProvider.suggest(
      new String[]{"pos1", "pos2"}, var1
   );
   private static final SuggestionProvider<CommandSourceStack> POINT_OWNER_SUGGESTIONS = (var0, var1) -> SharedSuggestionProvider.suggest(
      new String[]{"red", "blue", "neutral"}, var1
   );
   private static final SuggestionProvider<CommandSourceStack> TEAM_SUGGESTIONS = (var0, var1) -> SharedSuggestionProvider.suggest(
      new String[]{"red", "blue", "adm", "none"}, var1
   );
   public static FLPVServerEvents.MapRenderTask activeRenderTask = null;
   private static final Set<UUID> EXECUTING_DEATH = ConcurrentHashMap.newKeySet();
   private static final Map<UUID, Integer> DIED_TICK = new ConcurrentHashMap<>();
   private static final Map<UUID, Object[]> QUICK_FP = new ConcurrentHashMap<>();
   private static final int SYNC_SNAPSHOT_TICKS = 4;
   private static Object[] syncSnap;
   private static int syncSnapTick = Integer.MIN_VALUE;
   private static final Map<Class<?>, Boolean> CORPSE_CLASSES = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVTeam> SERVER_VEHICLE_TEAM_MAP = new ConcurrentHashMap<>();
   private static final Map<UUID, String> SERVER_VEHICLE_FACTION_MAP = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVServerEvents.TrackedVehicle> PERSISTENT_TRACKED_VEHICLES = new ConcurrentHashMap<>();
   private static Double p1X = null;
   private static Double p1Z = null;
   private static final ExecutorService MAP_ENCODER = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1 = new Thread(var0, "FLPV-map-encoder");
      var1.setDaemon(true);
      var1.setPriority(1);
      return var1;
   });
   public static int mapSharedMaxSide = 4096;
   private static boolean EVERYWHERE_BREAK;

   public static Object getMtsVehicleFromEntity(Entity var0) {
      return FLPVUtils.getMtsVehicleFromEntity(var0);
   }

   public static FLPVServerEvents.AttackerInfo resolveAttackerInfo(DamageSource var0) {
      if (var0 == null) {
         return null;
      } else {
         Entity var1 = var0.getDirectEntity();
         Entity var2 = var0.getEntity();
         if (var1 instanceof BaseMineEntity var3 && var3.getOwnerUUID() != null) {
            return new FLPVServerEvents.AttackerInfo(var3.getOwnerUUID(), FLPVServerEvents.KillType.MINE);
         } else if (var2 instanceof BaseMineEntity var6 && var6.getOwnerUUID() != null) {
            return new FLPVServerEvents.AttackerInfo(var6.getOwnerUUID(), FLPVServerEvents.KillType.MINE);
         } else if (var2 instanceof ServerPlayer var10) {
            return new FLPVServerEvents.AttackerInfo(var10.getUUID(), FLPVServerEvents.KillType.REGULAR);
         } else if (var1 instanceof ServerPlayer var9) {
            return new FLPVServerEvents.AttackerInfo(var9.getUUID(), FLPVServerEvents.KillType.REGULAR);
         } else if (var1 instanceof Projectile var7 && var7.getOwner() instanceof ServerPlayer var5) {
            return new FLPVServerEvents.AttackerInfo(var5.getUUID(), FLPVServerEvents.KillType.REGULAR);
         } else {
            UUID var8 = resolveMtsControllerFromSource(var1);
            if (var8 == null && var2 != null) {
               var8 = resolveMtsControllerFromSource(var2);
            }

            return var8 != null ? new FLPVServerEvents.AttackerInfo(var8, FLPVServerEvents.KillType.VEHICLE) : null;
         }
      }
   }

   public static UUID resolveMtsControllerFromSource(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Object var1 = getMtsVehicleFromEntity(var0);
            if (var1 == null) {
               return null;
            }

            if (var1 instanceof EntityBullet var2 && var2.gun != null) {
               if (var2.gun.getGunController() != null && var2.gun.getGunController().getID() != null) {
                  return var2.gun.getGunController().getID();
               }

               if (var2.gun.lastController != null && var2.gun.lastController.getID() != null) {
                  return var2.gun.lastController.getID();
               }

               if (var2.gun.rider != null && var2.gun.rider.getID() != null) {
                  return var2.gun.rider.getID();
               }

               if (var2.gun.vehicleOn != null) {
                  if (var2.gun.vehicleOn.rider != null && var2.gun.vehicleOn.rider.getID() != null) {
                     return var2.gun.vehicleOn.rider.getID();
                  }

                  if (var2.gun.vehicleOn.allParts != null) {
                     for (APart var4 : var2.gun.vehicleOn.allParts) {
                        if (var4.rider != null && var4.rider.getID() != null) {
                           return var4.rider.getID();
                        }
                     }
                  }
               }
            }

            if (var1 instanceof PartGun var6) {
               if (var6.getGunController() != null && var6.getGunController().getID() != null) {
                  return var6.getGunController().getID();
               }

               if (var6.lastController != null && var6.lastController.getID() != null) {
                  return var6.lastController.getID();
               }

               if (var6.rider != null && var6.rider.getID() != null) {
                  return var6.rider.getID();
               }

               if (var6.vehicleOn != null && var6.vehicleOn.rider != null && var6.vehicleOn.rider.getID() != null) {
                  return var6.vehicleOn.rider.getID();
               }
            }

            if (var1 instanceof APart var7) {
               if (var7.rider != null && var7.rider.getID() != null) {
                  return var7.rider.getID();
               }

               if (var7.vehicleOn != null && var7.vehicleOn.rider != null && var7.vehicleOn.rider.getID() != null) {
                  return var7.vehicleOn.rider.getID();
               }
            }

            if (var1 instanceof EntityVehicleF_Physics var8) {
               if (var8.rider != null && var8.rider.getID() != null) {
                  return var8.rider.getID();
               }

               if (var8.allParts != null) {
                  for (APart var10 : var8.allParts) {
                     if (var10.rider != null && var10.rider.getID() != null) {
                        return var10.rider.getID();
                     }
                  }
               }
            }
         } catch (Throwable var5) {
         }

         return null;
      }
   }

   public static boolean isOperatorId(UUID var0) {
      try {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         ServerPlayer var2 = var1 != null && var0 != null ? var1.getPlayerList().getPlayer(var0) : null;
         return var2 != null && var2.hasPermissions(2);
      } catch (Throwable var3) {
         return false;
      }
   }

   public static boolean isMatchRunning() {
      return currentGameState == FLPVServerEvents.GameState.RUNNING;
   }

   public static int deferredBaseCount() {
      return DEFERRED_BASE.size();
   }

   public static boolean hasDeferredBase(UUID var0) {
      return var0 != null && DEFERRED_BASE.containsKey(var0);
   }

   private static boolean corpseStillPending(ServerPlayer var0) {
      try {
         return !ModList.get().isLoaded("ragdollifiedpc") ? false : PendingCorpseStore.get(var0.server.overworld()).pending.containsKey(var0.getUUID());
      } catch (Throwable var2) {
         return false;
      }
   }

   private static void tickDeferredBase(ServerPlayer var0) {
      FLPVServerEvents.DeferredBase var1 = DEFERRED_BASE.get(var0.getUUID());
      if (var1 != null) {
         long var2 = var0.server.getTickCount();
         if (var2 >= var1.earliestTick()) {
            if (var2 >= var1.latestTick() || !corpseStillPending(var0)) {
               if (var0.isAlive() && var0.isSpectator()) {
                  DEFERRED_BASE.remove(var0.getUUID());
                  moveDead(var0, var1.x(), var1.y(), var1.z());
                  spectatorLocks.put(var0.getUUID(), new FLPVServerEvents.LockedPos(var1.x(), var1.y(), var1.z()));
               } else {
                  if (var2 > var1.latestTick() + 600L) {
                     DEFERRED_BASE.remove(var0.getUUID());
                  }
               }
            }
         }
      }
   }

   public static void tickAutoBase(ServerPlayer var0) {
      Long var1 = RESPAWN_COOLDOWN_ENDS.get(var0.getUUID());
      if (var1 != null && System.currentTimeMillis() >= var1 + 0L) {
         if (var0.isAlive() && var0.isSpectator() && !DEFERRED_BASE.containsKey(var0.getUUID())) {
            if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
               if (!FLPVTeams.teamOf(var0).isPlayable() || FLPVOnboarding.isPending(var0.getUUID())) {
                  RESPAWN_COOLDOWN_ENDS.remove(var0.getUUID());
               } else if (!FLPVHomeSpawn.loading(var0, var1)) {
                  if (isPlayerKnocked(var0.getUUID())) {
                     FLPVKnockState.clearStale(var0.getUUID());
                  }

                  ServerPacketHandler.respawnAtBase(var0);
                  if (var0.isSpectator() && !FLPVKpz.isCuffed(var0.getUUID())) {
                     ServerPacketHandler.forceBase(var0);
                  }

                  if (var0.isSpectator()) {
                     RESPAWN_COOLDOWN_ENDS.put(var0.getUUID(), System.currentTimeMillis() + 60000L - 0L);
                     FLPV.LOGGER.info("[FLPV] auto base: {} is still a spectator, next try in {} s", var0.getGameProfile().getName(), 60L);
                  } else {
                     RESPAWN_COOLDOWN_ENDS.remove(var0.getUUID());
                  }
               }
            }
         }
      }
   }

   public static void tickDeadTooLong(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();

      for (ServerPlayer var4 : List.copyOf(var0.getPlayerList().getPlayers())) {
         UUID var5 = var4.getUUID();
         if (var4.isDeadOrDying() && !var4.hasDisconnected() && var4.connection != null) {
            long var6 = DEAD_SINCE.computeIfAbsent(var5, var2 -> var1);
            if (var1 - var6 >= 8000L) {
               DEAD_SINCE.remove(var5);
               FLPV.LOGGER.info("[FLPV] {} lay dead {} s without a respawn: respawned by the server", var4.getGameProfile().getName(), (var1 - var6) / 1000L);
               var4.connection.player = var0.getPlayerList().respawn(var4, false);
            }
         } else {
            DEAD_SINCE.remove(var5);
         }
      }

      DEAD_SINCE.keySet().removeIf(var1x -> var0.getPlayerList().getPlayer(var1x) == null);
   }

   public static Long stuckSinceForTests(UUID var0) {
      return STUCK_SINCE.get(var0);
   }

   public static void tickStuckSpectator(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      if (var0.isSpectator()
         && var0.isAlive()
         && !var0.hasPermissions(2)
         && !RESPAWN_COOLDOWN_ENDS.containsKey(var1)
         && !DEFERRED_BASE.containsKey(var1)
         && FLPVAuthStorage.isAuthenticated(var1)
         && FLPVTeams.teamOf(var0).isPlayable()
         && !FLPVOnboarding.isPending(var1)) {
         long var2 = System.currentTimeMillis();
         long var4 = STUCK_SINCE.computeIfAbsent(var1, var2x -> var2);
         if (var2 - var4 >= 60000L) {
            STUCK_SINCE.remove(var1);
            FLPV.LOGGER.info("[FLPV] {} stood a spectator {} s with no respawn timer: to the base", var0.getGameProfile().getName(), (var2 - var4) / 1000L);
            RESPAWN_COOLDOWN_ENDS.put(var1, var2 - 0L);
            FLPVKits.KEEP_ONCE.add(var1);

            try {
               tickAutoBase(var0);
            } finally {
               FLPVKits.KEEP_ONCE.remove(var1);
            }
         }
      } else {
         STUCK_SINCE.remove(var1);
      }
   }

   public static void rememberPlayMode(ServerPlayer var0) {
      if (var0 != null && FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         GameType var1 = var0.gameMode.getGameModeForPlayer();
         String var2 = var1 != GameType.SURVIVAL && var1 != GameType.ADVENTURE ? "none" : var1.getName();
         CompoundTag var3 = var0.getPersistentData();
         if (!var2.equals(var3.getString("flpv_play_mode"))) {
            var3.putString("flpv_play_mode", var2);
         }
      }
   }

   public static void restoreAfterLogin(ServerPlayer var0, @Nullable GameType var1) {
      UUID var2 = var0.getUUID();
      if (var1 == GameType.CREATIVE) {
         var0.setGameMode(GameType.CREATIVE);
      } else {
         CompoundTag var3 = var0.getPersistentData();
         GameType var4 = null;
         if (var3.contains("flpv_play_mode")) {
            String var5 = var3.getString("flpv_play_mode");
            if (GameType.SURVIVAL.getName().equals(var5)) {
               var4 = GameType.SURVIVAL;
            } else if (GameType.ADVENTURE.getName().equals(var5)) {
               var4 = GameType.ADVENTURE;
            }
         } else if (var1 == GameType.SURVIVAL || var1 == GameType.ADVENTURE) {
            var4 = var1;
         }

         boolean var6 = var4 != null
            && var0.isAlive()
            && !RESPAWN_COOLDOWN_ENDS.containsKey(var2)
            && !DEFERRED_BASE.containsKey(var2)
            && !isPlayerKnocked(var2)
            && !FLPVOnboarding.confined(var0);
         if (!var6) {
            var0.setGameMode(GameType.SPECTATOR);
            if (var0.isAlive() && !RESPAWN_COOLDOWN_ENDS.containsKey(var2) && !DEFERRED_BASE.containsKey(var2) && !isPlayerKnocked(var2)) {
               STUCK_SINCE.put(var2, System.currentTimeMillis() - 60000L + 5000L);
            }
         } else {
            var0.setGameMode(var4);
            spectatorLocks.remove(var2);
            STUCK_SINCE.remove(var2);
            var0.fallDistance = 0.0F;
            FLPV.LOGGER.info("[FLPV] {} logged in: back in {} where he left", var0.getGameProfile().getName(), var4.getName());
            FLPVSeatReturn.giveBack(var0);
         }
      }
   }

   private static FLPVServerEvents.LockedPos underCeiling(ServerPlayer var0, FLPVServerEvents.LockedPos var1) {
      ServerLevel var2 = var0.serverLevel();
      AABB var3 = var0.getDimensions(Pose.STANDING).makeBoundingBox(var1.x, var1.y, var1.z);

      for (int var4 = Mth.floor(var3.minX) >> 4; var4 <= Mth.floor(var3.maxX) >> 4; var4++) {
         for (int var5 = Mth.floor(var3.minZ) >> 4; var5 <= Mth.floor(var3.maxZ) >> 4; var5++) {
            if (var2.getChunkSource().getChunkNow(var4, var5) == null) {
               return var1;
            }
         }
      }

      if (var2.noCollision(var3)) {
         return var1;
      } else {
         for (double var6 = 0.5; var6 <= 3.0; var6 += 0.5) {
            if (var2.noCollision(var3.move(0.0, -var6, 0.0))) {
               return new FLPVServerEvents.LockedPos(var1.x, var1.y - var6, var1.z);
            }
         }

         return var1;
      }
   }

   public static boolean smallerSide(FLPVTeam var0) {
      if (var0 != null && var0.isPlayable()) {
         FLPVTeam var1 = var0 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED;
         return FLPVRoster.count(var0) < FLPVRoster.count(var1);
      } else {
         return false;
      }
   }

   public static int smallerSideCooldown(FLPVTeam var0, int var1) {
      return smallerSide(var0) ? (int)Math.ceil(var1 / 1.5) : var1;
   }

   public static int noteDeathCooldownSeconds(UUID var0, long var1) {
      return deathCooldownSeconds(var0, var1, true);
   }

   public static int deathCooldownSeconds(UUID var0, long var1, boolean var3) {
      ArrayDeque<Long> var4 = RECENT_DEATHS.computeIfAbsent(var0, var0x -> new ArrayDeque<>());
      synchronized (var4) {
         while (!var4.isEmpty() && var1 - var4.peekFirst() > 600000L) {
            var4.pollFirst();
         }

         if (var3) {
            var4.addLast(var1);
         }

         return Math.min(30, 30 + 0 * (var4.size() - (var3 ? 1 : 0)));
      }
   }

   public static void stuckSinceForTests(UUID var0, long var1) {
      STUCK_SINCE.put(var0, var1);
   }

   public static void forgetRecentDeaths(UUID var0) {
      RECENT_DEATHS.remove(var0);
      STUCK_SINCE.remove(var0);
   }

   public static void lockSpectator(UUID var0, double var1, double var3, double var5) {
      spectatorLocks.put(var0, new FLPVServerEvents.LockedPos(var1, var3, var5));
   }

   public static void preloadArrival(ServerLevel var0, double var1, double var3) {
      if (var0 != null && Double.isFinite(var1) && Double.isFinite(var3)) {
         ChunkPos var5 = new ChunkPos(Mth.floor(var1) >> 4, Mth.floor(var3) >> 4);
         var0.getChunkSource().addRegionTicket(ARRIVAL, var5, 2, var5);
      }
   }

   public static double surfaceYNow(ServerLevel var0, double var1, double var3, double var5) {
      int var7 = Mth.floor(var1);
      int var8 = Mth.floor(var3);
      LevelChunk var9 = var0.getChunkSource().getChunkNow(var7 >> 4, var8 >> 4);
      return var9 == null ? var5 : var9.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var7 & 15, var8 & 15) + 1;
   }

   private static void moveDead(ServerPlayer var0, double var1, double var3, double var5) {
      preloadArrival(var0.serverLevel(), var1, var5);
      var0.teleportTo(var0.serverLevel(), var1, var3, var5, var0.getYRot(), var0.getXRot());
   }

   public static double[] redirectDead(ServerPlayer var0, double var1, double var3, double var5) {
      UUID var7 = var0.getUUID();
      FLPVServerEvents.DeferredBase var8 = DEFERRED_BASE.get(var7);
      if (var8 != null) {
         DEFERRED_BASE.put(
            var7, new FLPVServerEvents.DeferredBase(var1, var3, var5, var8.deathX(), var8.deathY(), var8.deathZ(), var8.earliestTick(), var8.latestTick())
         );
         preloadArrival(var0.serverLevel(), var1, var5);
         return new double[]{var8.x(), var8.y(), var8.z()};
      } else {
         FLPVServerEvents.LockedPos var9 = spectatorLocks.get(var7);
         double[] var10 = var9 == null ? new double[]{var0.getX(), var0.getY(), var0.getZ()} : new double[]{var9.x, var9.y, var9.z};
         if (var0.isAlive() && var0.isSpectator()) {
            moveDead(var0, var1, var3, var5);
         } else {
            preloadArrival(var0.serverLevel(), var1, var5);
         }

         spectatorLocks.put(var7, new FLPVServerEvents.LockedPos(var1, var3, var5));
         return var10;
      }
   }

   public static void noteAttacker(ServerPlayer var0, UUID var1, FLPVServerEvents.KillType var2) {
      if (var0 != null && var1 != null && !var1.equals(var0.getUUID())) {
         UUID var3 = downer(var0);
         if (var3 == null || var3.equals(var1)) {
            lastAttackerMap.put(var0.getUUID(), var1);
            lastAttackerWasMine.put(var0.getUUID(), var2 == FLPVServerEvents.KillType.MINE);
            lastAttackerWasVehicle.put(var0.getUUID(), var2 == FLPVServerEvents.KillType.VEHICLE);
            lastAttackerAt.put(var0.getUUID(), System.currentTimeMillis());
         }
      }
   }

   public static boolean killCreditFresh(UUID var0, long var1) {
      Long var3 = lastAttackerAt.get(var0);
      return var3 != null && var1 - var3 <= 60000L;
   }

   public static UUID downer(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      if (!FLPVKnockState.isKnocked(var1)) {
         DOWNED_BY.remove(var1);
         return null;
      } else {
         return DOWNED_BY.computeIfAbsent(
               var1,
               var0x -> {
                  UUID var1x = killCreditFresh(var0x, System.currentTimeMillis()) ? lastAttackerMap.get(var0x) : null;
                  return new FLPVServerEvents.Downer(
                     var1x,
                     var1x != null && Boolean.TRUE.equals(lastAttackerWasMine.get(var0x)),
                     var1x != null && Boolean.TRUE.equals(lastAttackerWasVehicle.get(var0x))
                  );
               }
            )
            .by();
      }
   }

   private static void keepDownedKillCredit(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();

      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         downer(var4);
         if (FLPVKnockState.isKnocked(var4.getUUID())) {
            lastAttackerAt.computeIfPresent(var4.getUUID(), (var2, var3) -> var1 - var3 <= 60000L ? var1 : var3);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onAttackNoteKiller(LivingAttackEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.isCreative() && !var1.isSpectator()) {
         if (!FLPVKnockState.isFinalizingDeath(var1.getUUID()) && !isSpawnProtected(var1.getUUID())) {
            FLPVServerEvents.AttackerInfo var4 = resolveAttackerInfo(var0.getSource());
            if (var4 != null) {
               noteAttacker(var1, var4.uuid(), var4.type());
            }

            UUID var3 = downer(var1);
            if (var3 == null || var4 != null && var3.equals(var4.uuid())) {
               FLPVDeathCause.note(var1, var4 == null ? null : var4.uuid(), var0.getSource());
            }
         }
      }
   }

   public static void updateTicketBars() {
      RED_TICKET_BAR.setVisible(false);
      BLUE_TICKET_BAR.setVisible(false);
   }

   public static void addTicketBars(ServerPlayer var0) {
      RED_TICKET_BAR.addPlayer(var0);
      BLUE_TICKET_BAR.addPlayer(var0);
   }

   public static void removeTicketBars(ServerPlayer var0) {
      RED_TICKET_BAR.removePlayer(var0);
      BLUE_TICKET_BAR.removePlayer(var0);
   }

   private static Item lrMeleeItem() {
      if (!lrMeleeLooked) {
         Item var0 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("lrtactical", "melee"));
         lrMelee = var0 == Items.AIR ? null : var0;
         lrMeleeLooked = true;
      }

      return lrMelee;
   }

   public static boolean isPatchVest(ItemStack var0) {
      if (var0.getItem() instanceof KitArmorItem var1 && var1.getType() == Type.CHESTPLATE) {
         return true;
      } else {
         ResourceLocation var3 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var3 != null && "fracturepoint".equals(var3.getNamespace()) ? PATCH_VEST.computeIfAbsent(var0.getItem(), var1x -> {
            FLPVFractureArmor.Item var2 = FLPVFractureArmor.of(var3.toString());
            return var2 != null && "vest".equals(var2.kind());
         }) : false;
      }
   }

   public static void syncArmorPatch(ItemStack var0, String var1) {
      if (!var0.isEmpty()) {
         CompoundTag var2 = var0.getTag();
         boolean var3 = var2 != null && var2.contains("WarbornPatches");
         boolean var4 = isPatchVest(var0);
         if (var4 || var3) {
            if (var4 && var1 != null && !var1.isEmpty()) {
               if (var3) {
                  ListTag var5 = var2.getList("WarbornPatches", 8);
                  if (var5.size() == 1 && var1.equals(var5.getString(0))) {
                     return;
                  }
               }

               ListTag var6 = new ListTag();
               var6.add(StringTag.valueOf(var1));
               var0.getOrCreateTag().put("WarbornPatches", var6);
            } else if (var3) {
               var2.remove("WarbornPatches");
               if (var2.isEmpty()) {
                  var0.setTag(null);
               }
            }
         }
      }
   }

   public static void protectSpawn(UUID var0) {
      spawnProtectionUntil.put(var0, System.currentTimeMillis() + 5000L);
   }

   public static boolean isSpawnProtected(UUID var0) {
      if (FLPVLoginShield.active(var0)) {
         return true;
      } else {
         Long var1 = spawnProtectionUntil.get(var0);
         if (var1 == null) {
            return false;
         } else if (System.currentTimeMillis() >= var1) {
            spawnProtectionUntil.remove(var0);
            return false;
         } else {
            return true;
         }
      }
   }

   public static void removeSpawnProtection(UUID var0) {
      spawnProtectionUntil.remove(var0);
   }

   public static boolean isPlayerKnocked(UUID var0) {
      return FLPVKnockState.isKnocked(var0);
   }

   public static void knockPlayer(ServerPlayer var0) {
      if (var0 != null) {
         FLPVKnockState.tryKnockdown(var0, var0.damageSources().generic());
      }
   }

   public static void unknockPlayer(ServerPlayer var0) {
      if (var0 != null) {
         knockedPlayers.remove(var0.getUUID());
         knockTime.remove(var0.getUUID());
         FLPVKnockState.setKnocked(var0.getUUID(), false);
         FLPVKnockState.revive(var0);
         activeRevivers.remove(var0.getUUID());
         reviveStarted.remove(var0.getUUID());
      }
   }

   public static void handlePlayerRevive(ServerPlayer var0, UUID var1) {
      ServerPlayer var2 = var0.server.getPlayerList().getPlayer(var1);
      if (var2 != null && isPlayerKnocked(var1) && canReviveTarget(var0, var2)) {
         double var3 = var0.distanceToSqr(var2);
         Object[] var5 = reviveStarted.get(var1);
         boolean var6 = testInstantRevive || var5 != null && var0.getUUID().equals(var5[0]) && System.currentTimeMillis() - (Long)var5[1] >= 9000L;
         if (var3 <= 16.0 && var6) {
            unknockPlayer(var2);
            var2.setHealth(10.0F);
            FLPVTeam var7 = FLPVTeams.teamOf(var0);
            String var8 = "§aИгрок " + var0.getGameProfile().getName() + " поднял " + var2.getGameProfile().getName() + "!";

            for (ServerPlayer var10 : var0.server.getPlayerList().getPlayers()) {
               if (FLPVTeams.teamOf(var10) == var7) {
                  var10.sendSystemMessage(Component.literal(var8));
               }
            }
         }
      }
   }

   public static void handleReviveStateChange(ServerPlayer var0, UUID var1, boolean var2) {
      if (var2) {
         ServerPlayer var3 = var0.server.getPlayerList().getPlayer(var1);
         if (var3 != null && isPlayerKnocked(var1) && canReviveTarget(var0, var3) && var0.distanceToSqr(var3) <= 16.0) {
            activeRevivers.put(var1, var0.getUUID());
            Object[] var4 = reviveStarted.get(var1);
            if (var4 == null || !var0.getUUID().equals(var4[0])) {
               reviveStarted.put(var1, new Object[]{var0.getUUID(), System.currentTimeMillis()});
            }

            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), new ReviveSyncPacket(var0.getGameProfile().getName()));
         }
      } else if (var0.getUUID().equals(activeRevivers.get(var1))) {
         activeRevivers.remove(var1);
         ServerPlayer var5 = var0.server.getPlayerList().getPlayer(var1);
         if (var5 != null) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var5), new ReviveSyncPacket(""));
         }
      }
   }

   @SubscribeEvent
   public static void onRightClickItem(RightClickItem var0) {
      if (isPlayerKnocked(var0.getEntity().getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLeftClickBlock(LeftClickBlock var0) {
      if (isPlayerKnocked(var0.getEntity().getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onAttackEntity(AttackEntityEvent var0) {
      if (isPlayerKnocked(var0.getEntity().getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onItemToss(ItemTossEvent var0) {
      if (isPlayerKnocked(var0.getPlayer().getUUID())) {
         var0.setCanceled(true);
         var0.getPlayer().getInventory().add(var0.getEntity().getItem());
      }
   }

   @SubscribeEvent
   public static void onItemPickup(EntityItemPickupEvent var0) {
      if (isPlayerKnocked(var0.getEntity().getUUID()) || FLPVCrateEntity.carriedBy(var0.getEntity())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onEntityInteract(EntityInteract var0) {
      if (isPlayerKnocked(var0.getEntity().getUUID())) {
         var0.setCanceled(true);
      } else {
         if (var0.getEntity() instanceof ServerPlayer var1) {
            Entity var15 = var0.getTarget();
            if (var15 != null) {
               Object var3 = null;
               if (var15 instanceof ServerPlayer var4 && FLPVKnockState.isKnocked(var4.getUUID())) {
                  var3 = var4.getUUID();
               } else {
                  var3 = FLPVKnockState.getDownedPlayerUUID(var15.getId());
               }

               if (var3 != null) {
                  ServerPlayer var22 = var1.server != null ? var1.server.getPlayerList().getPlayer((UUID)var3) : null;
                  if (var22 != null) {
                     FLPVTeam var5 = FLPVTeams.teamOf(var1);
                     FLPVTeam var6 = FLPVTeams.teamOf(var22);
                     if (var5 != var6 || !var5.isPlayable()) {
                        var0.setCanceled(true);
                        var0.setCancellationResult(InteractionResult.FAIL);
                        return;
                     }
                  }
               }
            }
         }

         if (var0.getEntity() != null) {
            ItemStack var13 = var0.getEntity().getMainHandItem();
            if (!var13.isEmpty() && (var13.getItem() instanceof IGun || var13.getItem().getClass().getName().contains("Gun"))) {
               return;
            }
         }

         if (var0.getTarget() instanceof RagdollEntity var14) {
            if (var14.isCorpse() && var0.getEntity() instanceof ServerPlayer var19) {
               var14.openLootMenu(var19);
               var0.setCanceled(true);
               var0.setCancellationResult(InteractionResult.SUCCESS);
            }
         } else if (var0.getTarget() != null && var0.getEntity() instanceof ServerPlayer var16) {
            String var21 = var0.getTarget().getClass().getName();
            if (var21.contains("CorpseEntity") || var21.contains("corpse")) {
               if (var16.isShiftKeyDown()) {
                  return;
               }

               try {
                  Container var24 = null;
                  if (var0.getTarget() instanceof CorpseEntity var25) {
                     var24 = var25.getInventory();
                  } else {
                     Method var28 = var0.getTarget().getClass().getMethod("getInventory");
                     Object var7 = var28.invoke(var0.getTarget());
                     if (var7 instanceof Container var8) {
                        var24 = var8;
                     } else if (var7 instanceof IItemHandler var9) {
                        SimpleContainer var10 = new SimpleContainer(var9.getSlots());

                        for (int var11 = 0; var11 < var9.getSlots(); var11++) {
                           var10.setItem(var11, var9.getStackInSlot(var11));
                        }

                        var24 = var10;
                     }
                  }

                  if (var24 != null) {
                     String var26 = var0.getTarget().getDisplayName().getString();
                     String var29 = var26 != null && !var26.isBlank() ? var26 : "Труп";
                     Container var30 = var24;
                     NetworkHooks.openScreen(
                        var16,
                        new SimpleMenuProvider(
                           (var2, var3x, var4x) -> new ReforgerInventoryMenu(var2, var3x, var30, var0.getTarget()), Component.literal(var29)
                        ),
                        var3x -> {
                           var3x.writeInt(var0.getTarget().getId());
                           var3x.writeInt(var30.getContainerSize());
                           var3x.writeUtf(var29);
                        }
                     );
                     var0.setCanceled(true);
                     var0.setCancellationResult(InteractionResult.SUCCESS);
                     return;
                  }
               } catch (Throwable var12) {
                  if (FLPVDeadPlayerLootManager.openNearestLootMenu(var16, var0.getTarget().position(), 3.5)) {
                     var0.setCanceled(true);
                     var0.setCancellationResult(InteractionResult.SUCCESS);
                  }
               }
            }
         }
      }
   }

   private static boolean canReviveTarget(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == null || var1 == null || var0.getUUID().equals(var1.getUUID())) {
         return false;
      } else if (var0.isAlive() && !var0.isSpectator() && !isPlayerKnocked(var0.getUUID())) {
         String var2 = FLPVFriendlyFire.factionOf(var0.getUUID());
         return !var2.isEmpty() && var2.equals(FLPVFriendlyFire.factionOf(var1.getUUID()));
      } else {
         return false;
      }
   }

   public static void handlePlayerSuicideHold(ServerPlayer var0, boolean var1) {
      if (var0 != null && isPlayerKnocked(var0.getUUID())) {
         if (var1 && !FLPVKpz.isCuffed(var0.getUUID())) {
            long var2 = System.currentTimeMillis();
            if (!SUICIDE_HOLD_START.containsKey(var0.getUUID())) {
               SUICIDE_HOLD_START.put(var0.getUUID(), var2);
            }

            SUICIDE_LAST_TICK.put(var0.getUUID(), var2);
            long var4 = var2 - SUICIDE_HOLD_START.get(var0.getUUID());
            if (var4 >= 9800L) {
               SUICIDE_HOLD_START.remove(var0.getUUID());
               SUICIDE_LAST_TICK.remove(var0.getUUID());
               executePlayerDeath(var0, var0.damageSources().genericKill());
            }
         } else {
            SUICIDE_HOLD_START.remove(var0.getUUID());
            SUICIDE_LAST_TICK.remove(var0.getUUID());
         }
      } else {
         if (var0 != null) {
            SUICIDE_HOLD_START.remove(var0.getUUID());
            SUICIDE_LAST_TICK.remove(var0.getUUID());
         }
      }
   }

   public static void handlePlayerGiveUp(ServerPlayer var0) {
      if (var0 != null) {
         executePlayerDeath(var0, var0.damageSources().genericKill());
      }
   }

   public static void triggerExplosionSuppression(ServerLevel var0, Vec3 var1, double var2, float var4) {
      for (ServerPlayer var6 : var0.getServer().getPlayerList().getPlayers()) {
         if (var6.level().dimension() == var0.dimension()) {
            double var7 = var6.getEyePosition().distanceTo(var1);
            if (var7 <= var2) {
               double var9 = 1.0 - var7 / var2;
               float var11 = (float)(var9 * var4);
               if (var11 > 0.001F) {
                  boolean var12 = false;
                  Vec3 var13 = var6.getEyePosition();
                  Vec3 var14 = var6.position().add(0.0, 0.1, 0.0);
                  Vec3[] var15 = new Vec3[]{var14, var6.getBoundingBox().getCenter(), var13};

                  for (Vec3 var19 : var15) {
                     ClipContext var20 = new ClipContext(var1, var19, Block.COLLIDER, Fluid.NONE, var6);
                     if (var0.clip(var20).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                        var12 = true;
                        break;
                     }
                  }

                  float var21 = var12 ? var11 : var11 * 0.15F;
                  if (var21 > 0.001F) {
                     sendSuppressionToPlayer(var6, var21);
                  }
               }
            }
         }
      }
   }

   public static void sendSuppressionToPlayer(ServerPlayer var0, float var1) {
      try {
         Class var2 = Class.forName("ru.liko.tacz_mechanics.network.SuppressionPacket");
         Constructor var3 = var2.getConstructor(float.class);
         Object var4 = var3.newInstance(var1);
         Class var5 = Class.forName("ru.liko.tacz_mechanics.network.ModNetworking");
         Field var6 = var5.getField("CHANNEL");
         SimpleChannel var7 = (SimpleChannel)var6.get(null);
         var7.send(PacketDistributor.PLAYER.with(() -> var0), var4);
      } catch (Throwable var8) {
      }
   }

   private static void notifyLockedPoint(ServerPlayer var0, CapturePoint var1) {
      long var2 = System.currentTimeMillis();
      Map var4 = lastLockedMessageTime.computeIfAbsent(var0.getUUID(), var0x -> new ConcurrentHashMap<>());
      Long var5 = (Long)var4.get(var1.letter());
      if (var5 == null || var2 - var5 > 10000L) {
         var4.put(var1.letter(), var2);
         var0.sendSystemMessage(Component.literal("§cТочка " + var1.letter() + " заблокирована! Сначала захватите/защитите предыдущую точку."));
      }
   }

   public static long getRespawnCooldownEnd(UUID var0) {
      return RESPAWN_COOLDOWN_ENDS.getOrDefault(var0, 0L);
   }

   public static void resetMatchState(MinecraftServer var0) {
      if (var0 != null) {
         FLPVServerPoints.loadFromConfig();
         FLPVServerSupplyPoints.loadFromConfig();
         FLPVSupply.zeroAll();
         FLPVServerData.zeroScores();
         FLPVLevels.resetAll();
         captureProgress.clear();
         capturingTeamMap.clear();
         scoreAccumulatorSeconds = 0;
         ServerNetworkHelper.sendPointsToAll(var0);
         ServerNetworkHelper.sendEconomyToAll(var0);
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplySyncPacket(FLPVSupply.snapshot()));
         ServerNetworkHelper.sendScoresToAll(var0);
      }
   }

   private static void updateGameState(FLPVServerEvents.GameState var0) {
      if (var0 == FLPVServerEvents.GameState.NONE) {
         if (var0 == FLPVServerEvents.GameState.STARTING || var0 == FLPVServerEvents.GameState.RUNNING || var0 == FLPVServerEvents.GameState.NONE) {
            matchEndProcessed = false;
         }

         if (var0 == FLPVServerEvents.GameState.NONE && currentGameState != FLPVServerEvents.GameState.NONE) {
            MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
            if (var1 != null) {
               resetMatchState(var1);
            }
         }

         if (var0 == FLPVServerEvents.GameState.RUNNING && currentGameState != FLPVServerEvents.GameState.RUNNING) {
            matchStartMillis = System.currentTimeMillis();
            timerEndMillis = matchStartMillis + 5400000L;
            FLPVSupply.setBaseSupply(FLPVTeam.RED, 5000);
            FLPVSupply.setBaseSupply(FLPVTeam.BLUE, 5000);
         } else if (var0 != FLPVServerEvents.GameState.RUNNING) {
            matchStartMillis = 0L;
         }

         if (var0 == FLPVServerEvents.GameState.STARTING && currentGameState != FLPVServerEvents.GameState.STARTING) {
            FLPVServerData.resetEconomy();
            MinecraftServer var2 = ServerLifecycleHooks.getCurrentServer();
            if (var2 != null) {
               ServerNetworkHelper.sendEconomyToAll(var2);
               FLPVTeamLeaderManager.startElection(var2, 60000L);
            }
         }

         currentGameState = var0;
         updateTicketBars();
      }
   }

   public static FLPVServerEvents.GameState getGameState() {
      return currentGameState;
   }

   public static long getTimerEndMillis() {
      return timerEndMillis;
   }

   public static boolean isPointBeingCaptured(char var0) {
      Double var1 = captureProgress.get(var0);
      return var1 != null && var1 > 0.0;
   }

   private FLPVServerEvents() {
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      FLPVWalletOutbox.start(var0.getServer());
      FLPVServerData.reload(var0.getServer());
      FLPVServerPoints.loadFromConfig();
      FLPVServerSupplyPoints.loadFromConfig();
      FLPVBases.loadFromConfig();
      FLPVZones.init();
      FLPVServerData.resetEconomy();
      FLPVBuild.clearRuntimeState();
      FLPVBuild.loadPersistentStructures(var0.getServer().overworld());
      FLPVSupply.resetAll();
      FLPVLevels.load();
      MinecraftServer var1 = var0.getServer();
      ((BooleanValue)var1.getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION)).set(false, var1);

      try {
         for (ServerLevel var3 : var1.getAllLevels()) {
            ArrayList<Entity> var4 = new ArrayList<>();

            for (Entity var6 : var3.getEntities().getAll()) {
               if (var6 != null && var6.getClass().getName().contains("CorpseEntity")) {
                  var4.add(var6);
               }
            }

            for (Entity var9 : var4) {
               var9.discard();
            }
         }
      } catch (Throwable var7) {
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      FLPVWalletOutbox.stop();
      FLPVDeathCause.clear();
      FLPVAreas.saveUsed();
      MinecraftServer var1 = var0.getServer();
      if (var1 != null) {
         for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
            if (var3 != null && var3.getGameProfile() != null) {
               String var4 = var3.getGameProfile().getName();
               FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var3.getUUID(), var4);
               if (var5 != null) {
                  FLPVUserDataManager.saveUserData(var4, var5);
                  FLPVBackendClient.syncUserDataAsync(var4, var5);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLoggedIn(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         if (currentGameState == FLPVServerEvents.GameState.ENDED) {
            var2.connection.disconnect(Component.literal("§cМатч завершен. Сервер перезагружается. Вход временно заблокирован."));
            return;
         }

         if (FLPVIdentityLog.refuseOtherCase(var2)) {
            return;
         }

         FLPVKnockState.clearLeftoverOnLogin(var2);
         FLPVLoadoutManager.fixInventoryGunIds(var2);
         PvPManager.onPlayerReconnect(var2);
         preAuthGameModes.put(var2.getUUID(), var2.gameMode.getGameModeForPlayer());
         var2.setGameMode(GameType.SPECTATOR);
         spectatorLocks.put(var2.getUUID(), new FLPVServerEvents.LockedPos(var2.getX(), var2.getY(), var2.getZ()));
         FLPVSpawnZone.sendNewcomer(var2);
         FLPVAuthStorage.handlePlayerJoin(var2);
         PLAYTIME_TICKS.put(var2.getUUID(), 0);
         FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var2.getUUID(), var2.getGameProfile().getName());
         FLPVDonate.onLogin(var2);
         FLPVBattleCoins.onLogin(var2);
         if (var3.equippedPatch != null && !var3.equippedPatch.isEmpty()) {
            EQUIPPED_PATCHES.put(var2.getUUID(), var3.equippedPatch);
         }

         if (var3.equippedKnife != null && !var3.equippedKnife.isEmpty()) {
            EQUIPPED_KNIVES.put(var2.getUUID(), var3.equippedKnife);
         }

         FLPVUserDataManager.refreshCoinsFromProfileApi(var2, true);
         FLPVUserDataManager.forgetSync(var2.getUUID());
         FLPVUserDataManager.triggerSync(var2);
         ServerNetworkHelper.sendStatsTo(var2);
         FLPVLevels.applyHealthBonus(var2);
         FLPVAirstrike.syncToPlayer(var2);
         FLPVBodyDamageSystem.syncToClient(var2);

         try {
            WrapperWorld var4 = WrapperWorld.getWrapperFor(var2.level());
            if (var4 != null) {
               for (EntityVehicleF_Physics var6 : var4.getEntitiesOfType(EntityVehicleF_Physics.class)) {
                  if (MtsProjectileCompat.isPosInBase(var6.position.x, var6.position.z)) {
                     var6.damageVar.setTo(0.0, false);

                     for (APart var8 : var6.allParts) {
                        var8.damageVar.setTo(0.0, false);
                     }
                  }
               }
            }
         } catch (Throwable var9) {
         }

         ServerNetworkHelper.sendRanksTo(var2);
         ServerNetworkHelper.sendUnitsTo(var2);
         ServerNetworkHelper.sendMapTo(var2);
         ServerNetworkHelper.sendPointsTo(var2);
         ServerNetworkHelper.sendScoresTo(var2);
         ServerNetworkHelper.sendEconomyTo(var2);
         ServerNetworkHelper.sendGameStateTo(var2);
         ServerNetworkHelper.sendMarkersAndLinesTo(var2);
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), new BasesSyncPacket(FLPVBases.all()));
         FLPVBuild.syncPlacedTo(var2);
         ServerNetworkHelper.sendTeamTo(var2);
         if (FLPVTeams.teamOf(var2.getUUID()) == FLPVTeam.ADM && FLPVTeams.refreshUniform(var2.getUUID())) {
            ServerNetworkHelper.sendUniformsToAll(var2.server);
         }

         ServerNetworkHelper.sendUniformsTo(var2);
         ServerNetworkHelper.sendSquadTo(var2);
         ServerNetworkHelper.sendFrequenciesTo(var2);
         FLPVTabList.sendTo(var2);
         FLPVTabList.requestUpdate();
         var2.refreshTabListName();
         long var10 = getRespawnCooldownEnd(var2.getUUID());
         long var11 = var10 - System.currentTimeMillis();
         if (var11 > 0L) {
            FLPVNetwork.CHANNEL
               .send(PacketDistributor.PLAYER.with(() -> var2), new RespawnCooldownSyncPacket(var11, FLPVDeathCause.last(var2.getUUID()), false));
            FLPVHomeSpawn.offer(var2);
         }

         FLPVTeamLeaderManager.syncTo(var2);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLogoutWhileKnocked(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.hasPermissions(2) && !var1.isCreative() && !var1.isSpectator() && var1.isAlive()) {
         UUID var5 = var1.getUUID();
         if (FLPVKnockState.isKnocked(var5) || isPlayerKnocked(var5)) {
            FLPV.LOGGER.info("[FLPV] {} left the game knocked down: dies where he lay", var1.getGameProfile().getName());

            try {
               if (!FLPVKnockState.finishDeath(var1)) {
                  var1.kill();
               }
            } catch (Throwable var4) {
               FLPV.LOGGER.warn("[FLPV] death of a knocked-down quitter failed", var4);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLoggedOut(PlayerLoggedOutEvent var0) {
      QUICK_FP.remove(var0.getEntity().getUUID());
      if (var0.getEntity() instanceof ServerPlayer var2) {
         rememberPlayMode(var2);
         FLPVTeamLeaderManager.handlePlayerDisconnect(var2);
         FLPVUserDataManager.forgetSync(var2.getUUID());
         removeTicketBars(var2);
         spectatorLocks.remove(var2.getUUID());
         DEFERRED_BASE.remove(var2.getUUID());
         STUCK_SINCE.remove(var2.getUUID());
         preAuthGameModes.remove(var2.getUUID());
         lastLockedMessageTime.remove(var2.getUUID());
         FLPVAuthStorage.handlePlayerLeave(var2.getUUID());
         FLPVRecruiterSessions.clear(var2.getUUID());
         FLPVServerTradeManager.onPlayerLeave(var2.getUUID());
         FLPVServerInteractionHandler.onPlayerLeave(var2.getUUID());
         FLPVMineManager.onPlayerLeave(var2.getUUID());
         ServerPacketHandler.ACTIVE_BANDAGE_HEALS.removeIf(var1 -> var1.playerUUID.equals(var2.getUUID()));
         UUID var3 = lastAttackerMap.get(var2.getUUID());
         boolean var4 = Boolean.TRUE.equals(lastAttackerWasMine.get(var2.getUUID()));
         PvPManager.onPlayerDisconnect(var2, var3, var4);
         LAST_COMBAT_TIMES.remove(var2.getUUID());
         FLPVSquads.disconnect(var2);
         FLPVTeam var5 = FLPVTeams.teamOf(var2);
         FLPVKits.cleanupMenuViewer(var2.getUUID());
         ServerNetworkHelper.removeFromQueue(var2);
         FLPVAreas.forget(var2);
         ServerNetworkHelper.sendSquadsToAll(var2.server);
         FLPVTabList.removePlayer(var2);
         FLPVTabList.requestUpdate();
         FLPVBuild.forgetClientState(var2.getUUID());

         try {
            String var6 = var2.getGameProfile().getName();
            FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var2.getUUID(), var6);
            if (var7 != null) {
               FLPVUserDataManager.saveUserData(var6, var7);
               FLPVBackendClient.syncUserDataAsync(var6, var7);
            }
         } catch (Throwable var8) {
         }
      }
   }

   @SubscribeEvent
   public static void onChunkWatch(Watch var0) {
      FLPVBuild.syncPlacedInChunk(var0.getPlayer(), var0.getPos());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onTaczStructureAmmoHit(AmmoHitBlockEvent var0) {
      if (!var0.getLevel().isClientSide && StructureCollisionWorld.isProjectileCollisionAt(var0.getLevel(), var0.getHitResult().getLocation())) {
         var0.setCanceled(false);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityJoinLevel(EntityJoinLevelEvent var0) {
      Entity var1 = var0.getEntity();
      if (var1 != null && var1.getClass().getName().contains("CorpseEntity") && var1.tickCount >= 7200) {
         var1.discard();
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPlayerDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         if (var2.isCreative() || var2.isSpectator()) {
            if (var2.isSpectator() && var2.getHealth() <= 0.0F && DIED_TICK.getOrDefault(var2.getUUID(), -1) == var2.server.getTickCount()) {
               var0.setCanceled(true);
            }

            return;
         }

         UUID var3 = var2.getUUID();
         if (FLPVKnockState.isFinalizingDeath(var3)) {
            FLPVKnockState.clearFinalDeath(var3);
            executePlayerDeath(var2, var0.getSource());
            return;
         }

         if (!FLPVKnockState.isKnocked(var3) && !FLPVVehicleLastStand.noKnockdown(var2)) {
            boolean var4 = FLPVKnockState.tryKnockdown(var2, var0.getSource());
            if (var4) {
               var0.setCanceled(true);
               var2.setHealth(5.0F);
               return;
            }
         }

         executePlayerDeath(var2, var0.getSource());
      }
   }

   public static void executePlayerDeath(ServerPlayer var0, DamageSource var1) {
      if (var0 != null) {
         UUID var2 = var0.getUUID();
         if (EXECUTING_DEATH.add(var2)) {
            try {
               FLPVBackpackKeep.keepAtDeath(var0);
               FLPVGunKeep.keepAtDeath(var0);
               FLPVRangeGun.atDeath(var0);
               FLPVNewbies.keepAtDeath(var0);
               FLPVGearKeep.keepAtDeath(var0);
               FLPVVehicleLastStand.forget(var2);
               knockedPlayers.remove(var2);
               knockTime.remove(var2);
               activeRevivers.remove(var2);
               reviveStarted.remove(var2);
               FLPVKnockState.setKnocked(var2, false);
               FLPVKnockState.finishDeath(var0);

               try {
                  FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new KnockSyncPacket(var2, false, 0L));
               } catch (Throwable var34) {
               }

               FLPVTeam var3 = FLPVTeams.teamOf(var0);
               FLPVStats.recordDeath(var2, var0.getGameProfile().getName(), var3);
               if (var3.isPlayable()) {
                  int var4 = FLPVSquads.getSquadNumber(var0.getUUID());
                  MapMarker var5 = FLPVMarkers.addMarker(
                     MapMarkerType.SKULL,
                     var0.getX(),
                     var0.getZ(),
                     var0.getGameProfile().getName(),
                     var0.getGameProfile().getName(),
                     var3,
                     var4,
                     var0.getX(),
                     var0.getZ(),
                     20000L
                  );
                  FLPVMarkers.tagFaction(var5.id(), var0.getUUID());

                  for (ServerPlayer var7 : var0.server.getPlayerList().getPlayers()) {
                     int var8 = FLPVSquads.getSquadNumber(var7.getUUID());
                     if (FLPVMarkers.isMarkerVisibleTo(var5, FLPVTeams.teamOf(var7), var8) && FLPVMarkers.visibleToFaction(var5.id(), var7)) {
                        FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var7), new MarkerAddPacket(var5));
                     }
                  }
               }

               Object var36 = null;
               boolean var38 = false;
               boolean var40 = false;
               FLPVServerEvents.AttackerInfo var42 = resolveAttackerInfo(var1);
               FLPVServerEvents.Downer var43 = DOWNED_BY.remove(var2);
               UUID var9 = null;
               if (var43 != null && var43.by() != null) {
                  var36 = var43.by();
                  var38 = var43.mine();
                  var40 = var43.vehicle();
                  if (var42 != null && !var36.equals(var42.uuid())) {
                     var9 = var42.uuid();
                  }
               } else if (var42 != null) {
                  var36 = var42.uuid();
                  var38 = var42.type() == FLPVServerEvents.KillType.MINE;
                  var40 = var42.type() == FLPVServerEvents.KillType.VEHICLE;
               } else {
                  var36 = lastAttackerMap.remove(var0.getUUID());
                  var38 = Boolean.TRUE.equals(lastAttackerWasMine.remove(var0.getUUID()));
                  var40 = Boolean.TRUE.equals(lastAttackerWasVehicle.remove(var0.getUUID()));
                  if (!killCreditFresh(var0.getUUID(), System.currentTimeMillis())) {
                     var36 = null;
                     var38 = false;
                     var40 = false;
                  }
               }

               lastAttackerAt.remove(var0.getUUID());
               lastAttackerMap.remove(var0.getUUID());
               lastAttackerWasMine.remove(var0.getUUID());
               lastAttackerWasVehicle.remove(var0.getUUID());
               boolean var10 = var9 != null && FLPVExecution.executing(var2, var9);
               if (var10) {
                  ServerPlayer var11 = var0.server.getPlayerList().getPlayer(var9);
                  if (var11 != null && FLPVFriendlyFire.hostile(var9, var2)) {
                     FLPVTrophies.onKill(var11, var2, true);
                  }
               }

               if (var36 != null && !var36.equals(var0.getUUID())) {
                  FLPVDailyTop.onKill(var0.server.getPlayerList().getPlayer((UUID)var36), var0);
               }

               if (var36 != null && !var36.equals(var0.getUUID())) {
                  FLPVDiag.kill(var0.server.getPlayerList().getPlayer((UUID)var36), var0);
               }

               if (var36 != null && !var36.equals(var0.getUUID()) && !FLPVWipe.running()) {
                  ServerPlayer var44 = var0.server.getPlayerList().getPlayer((UUID)var36);
                  if (var44 != null) {
                     FLPVTeams.teamOf(var44);
                  }

                  if (var44 != null && FLPVFriendlyFire.hostile(var44.getUUID(), var0.getUUID())) {
                     FLPVBattleCoins.addKill(var44, var0);
                  }
               }

               if (FLPVWipe.running() && var36 != null && !var36.equals(var0.getUUID())) {
                  ServerPlayer var45 = var0.server.getPlayerList().getPlayer((UUID)var36);
                  if (var45 != null) {
                     FLPVTeam var12 = FLPVTeams.teamOf(var45);
                     boolean var13 = false;
                     if (FLPVFriendlyFire.hostile(var45.getUUID(), var0.getUUID())) {
                        FLPVStats.recordKill(var45.getUUID(), var45.getGameProfile().getName(), var12);
                        FLPVBattleCoins.addKill(var45, var0);
                        FLPVUnitPerks.onPlayerKill(var45, var0);
                        FLPVShadedWar.onPersonKilled(var45, var0);
                        var13 = FLPVCapture.onKill(var45, var0);
                        FLPVCapture.onEnemyGroundKill(var45, var0);
                        if (var38) {
                           FLPVStats.recordMineKill(var45.getUUID(), var45.getGameProfile().getName(), var12);
                        }

                        if (var40) {
                           FLPVStats.recordVehicleKill(var45.getUUID(), var45.getGameProfile().getName(), var12);
                        }

                        int var14 = var38 ? FLPVLevels.getXpMineKill() : FLPVLevels.getXpPlayerKill();
                        String var15 = var38 ? "Убийство миной" : (var40 ? "Убийство техникой" : "Убийство");
                        FLPVLevels.addLevel(var45.getUUID(), var14, var15);
                     }

                     FLPVPmcPoints.onKill(var45, var0, var13);
                  }
               }

               int var46 = noteDeathCooldownSeconds(var0.getUUID(), System.currentTimeMillis());
               long var47 = Math.max(3000L, var46 * 1000L - FLPVExecution.darkFor(var0.getUUID()));
               long var48 = System.currentTimeMillis() + var47;
               RESPAWN_COOLDOWN_ENDS.put(var0.getUUID(), var48);
               FLPVNetwork.CHANNEL
                  .send(
                     PacketDistributor.PLAYER.with(() -> var0),
                     new RespawnCooldownSyncPacket(var47, FLPVDeathCause.atDeath(var0, (UUID)(var10 ? var9 : var36), var1), true)
                  );
               FLPVHomeSpawn.offer(var0);
               var0.setGameMode(GameType.SPECTATOR);
               double var16 = var0.getX();
               double var18 = var0.getY();
               double var20 = var0.getZ();
               double var22 = var0.getX();
               double var24 = var0.getY() + 3.0;
               double var26 = var0.getZ();
               double[] var28 = FLPVPmcZones.spawnOf(var0);
               if (var28 != null) {
                  var22 = var28[0];
                  var24 = var28[1] + 2.0;
                  var26 = var28[2];
               } else if (var3.isPlayable() && FLPVPoi.pmcOf(var0) == null) {
                  FLPVSpawns.SpawnPos var29 = FLPVSpawns.getBaseSpawn(var3.name());
                  if (var29 != null) {
                     var22 = var29.x();
                     var24 = var29.y() + 3.0;
                     var26 = var29.z();
                  } else {
                     MapBase var30 = getTeamBase(var3);
                     if (var30 != null) {
                        var22 = var30.centerX();
                        var26 = var30.centerZ();
                        var24 = surfaceYNow(var0.serverLevel(), var22, var26, var0.serverLevel().getSeaLevel() + 40) + 2.0;
                     }
                  }
               }

               if (ModList.get().isLoaded("ragdollifiedpc") && !var0.server.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
                  long var49 = var0.server.getTickCount();
                  DEFERRED_BASE.put(
                     var0.getUUID(), new FLPVServerEvents.DeferredBase(var22, var24, var26, var16, var18 + 1.5, var20, var49 + 30L, var49 + 260L)
                  );
                  var0.teleportTo(var0.serverLevel(), var16, var18 + 1.5, var20, var0.getYRot(), var0.getXRot());
                  spectatorLocks.put(var0.getUUID(), new FLPVServerEvents.LockedPos(var16, var18 + 1.5, var20));
                  preloadArrival(var0.serverLevel(), var22, var26);
               } else {
                  moveDead(var0, var22, var24, var26);
                  spectatorLocks.put(var0.getUUID(), new FLPVServerEvents.LockedPos(var22, var24, var26));
               }

               FLPVBodyDamageSystem.resetPlayer(var0);
               flpvHealFirstAid(var0);
            } finally {
               EXECUTING_DEATH.remove(var2);
               DIED_TICK.put(var2, var0.server.getTickCount());
               FLPVKnockState.clearFinalDeath(var2);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         var2.setGameMode(GameType.SPECTATOR);
         FLPVKnockState.setKnocked(var2.getUUID(), false);
         FLPVKnockState.clearFinalDeath(var2.getUUID());
         FLPVServerEvents.DeferredBase var3 = DEFERRED_BASE.get(var2.getUUID());
         if (var3 != null) {
            var2.teleportTo(var2.serverLevel(), var3.deathX(), var3.deathY(), var3.deathZ(), var2.getYRot(), var2.getXRot());
            spectatorLocks.put(var2.getUUID(), new FLPVServerEvents.LockedPos(var3.deathX(), var3.deathY(), var3.deathZ()));
            flpvHealFirstAid(var2);
            return;
         }

         FLPVTeam var4 = FLPVTeams.teamOf(var2);
         double var5 = var2.getX();
         double var7 = var2.getY() + 3.0;
         double var9 = var2.getZ();
         FLPVBaseRegistry.Base var11 = FLPVBaseRegistry.getAssignedBase(var2.getUUID());
         boolean var12 = false;
         if (var11 != null && var11.hasSpawn) {
            var5 = var11.spawnX;
            var7 = var11.spawnY + 3.0;
            var9 = var11.spawnZ;
            var12 = true;
         }

         double[] var13 = var12 ? null : FLPVPmcZones.spawnOf(var2);
         if (var13 != null) {
            var5 = var13[0];
            var7 = var13[1] + 3.0;
            var9 = var13[2];
            var12 = true;
         } else if (!var12 && FLPVPoi.pmcOf(var2) != null) {
            var12 = true;
         }

         if (!var12 && var4.isPlayable()) {
            FLPVSpawns.SpawnPos var14 = FLPVSpawns.getBaseSpawn(var4.name());
            if (var14 != null) {
               var5 = var14.x();
               var7 = var14.y() + 3.0;
               var9 = var14.z();
            } else {
               MapBase var15 = getTeamBase(var4);
               if (var15 != null) {
                  var5 = var15.centerX();
                  var9 = var15.centerZ();
                  var7 = surfaceYNow(var2.serverLevel(), var5, var9, var2.serverLevel().getSeaLevel() + 40) + 2.0;
               }
            }
         }

         moveDead(var2, var5, var7, var9);
         spectatorLocks.put(var2.getUUID(), new FLPVServerEvents.LockedPos(var5, var7, var9));
         FLPVHomeSpawn.again(var2);
         flpvHealFirstAid(var2);
      }
   }

   private static void flpvHealFirstAid(ServerPlayer var0) {
      FLPVBodyDamageSystem.resetPlayer(var0);
   }

   @SubscribeEvent
   public static void onSprintKickDoor(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         if (var1.isSprinting() && !var1.isSpectator() && var1.isAlive()) {
            if (var1.getMainHandItem().getItem() instanceof IGun) {
               Level var10 = var1.level();
               Direction var3 = var1.getDirection();
               BlockPos var4 = var1.blockPosition();

               for (int var5 = 0; var5 <= 1; var5++) {
                  BlockPos var6 = var4.above(var5).relative(var3);
                  BlockState var7 = var10.getBlockState(var6);
                  if (var7.getBlock() instanceof DoorBlock var8 && var7.hasProperty(DoorBlock.OPEN) && !(Boolean)var7.getValue(DoorBlock.OPEN)) {
                     var8.setOpen(var1, var10, var7, var6, true);
                     var10.playSound(null, var6, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0F, 0.8F);
                     break;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerSuffocate(LivingAttackEvent var0) {
      if (var0.getEntity() != null && !(var0.getEntity() instanceof ConvoyBotEntity) && !var0.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         double var1 = var0.getEntity().getX();
         double var3 = var0.getEntity().getZ();

         for (MapBase var6 : FLPVBases.all()) {
            if (var1 >= var6.minX() && var1 <= var6.maxX() && var3 >= var6.minZ() && var3 <= var6.maxZ()) {
               var0.setCanceled(true);
               return;
            }
         }
      }

      if (var0.getEntity() instanceof ServerPlayer && var0.getSource().is(DamageTypes.IN_WALL)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLivingHeal(LivingHealEvent var0) {
      if (var0.getEntity() instanceof Player) {
         for (StackTraceElement var4 : Thread.currentThread().getStackTrace()) {
            if (var4.getClassName().contains("FoodData")) {
               var0.setCanceled(true);
               return;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingEntityUseFinish(Finish var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         ItemStack var5 = var0.getItem();
         if (var5.isEmpty()) {
            return;
         }

         String var3 = ForgeRegistries.ITEMS.getKey(var5.getItem()).toString().toLowerCase(Locale.ROOT);
         if (var3.contains("medkit") || var3.contains("medical_bag") || var3.contains("first_aid_kit")) {
            float var7 = 12.0F;
            var1.setHealth(Math.min(var1.getMaxHealth(), var1.getHealth() + var7));
            FLPVBodyDamageSystem.healPart(var1, 1, var7, false);
         } else if (var3.contains("bandage") || var3.contains("bandaid") || var3.contains("plaster")) {
            float var6 = 6.0F;
            var1.setHealth(Math.min(var1.getMaxHealth(), var1.getHealth() + var6));
            FLPVBodyDamageSystem.healPart(var1, 1, var6, false);
         } else if (var3.contains("curative_pills")
            || var3.contains("pain_pills")
            || var3.contains("morphine")
            || var3.contains("stimpack")
            || var3.contains("elixir")) {
            float var4 = 4.0F;
            var1.setHealth(Math.min(var1.getMaxHealth(), var1.getHealth() + var4));
            var1.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
         }
      }
   }

   @SubscribeEvent
   public static void onEntityInteractSpecific(EntityInteractSpecific var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         Entity var7 = var0.getTarget();
         if (var7 == null) {
            return;
         }

         Object var3 = null;
         if (var7 instanceof ServerPlayer var4 && FLPVKnockState.isKnocked(var4.getUUID())) {
            var3 = var4.getUUID();
         } else {
            var3 = FLPVKnockState.getDownedPlayerUUID(var7.getId());
         }

         if (var3 != null) {
            ServerPlayer var9 = var1.server != null ? var1.server.getPlayerList().getPlayer((UUID)var3) : null;
            if (var9 != null) {
               FLPVTeam var5 = FLPVTeams.teamOf(var1);
               FLPVTeam var6 = FLPVTeams.teamOf(var9);
               if (var5 != var6 || !var5.isPlayable()) {
                  var0.setCanceled(true);
                  var0.setCancellationResult(InteractionResult.FAIL);
                  return;
               }
            }
         }
      }
   }

   private static boolean quickSlotsSettled(ServerPlayer var0) {
      Object[] var1 = QUICK_FP.get(var0.getUUID());
      if (var1 == null) {
         return false;
      } else {
         Inventory var2 = var0.getInventory();

         for (int var3 = 0; var3 < 9; var3++) {
            ItemStack var4 = var2.getItem(var3);
            if (var1[2 * var3] != var4.getItem() || var1[2 * var3 + 1] != var4.getTag()) {
               return false;
            }
         }

         return true;
      }
   }

   private static void quickSlotsRemember(ServerPlayer var0, boolean var1) {
      if (!var1) {
         QUICK_FP.remove(var0.getUUID());
      } else {
         Object[] var2 = QUICK_FP.computeIfAbsent(var0.getUUID(), var0x -> new Object[18]);
         Inventory var3 = var0.getInventory();

         for (int var4 = 0; var4 < 9; var4++) {
            ItemStack var5 = var3.getItem(var4);
            var2[2 * var4] = var5.getItem();
            var2[2 * var4 + 1] = var5.getTag();
         }
      }
   }

   private static boolean quickSlotInvalid(ServerPlayer var0, int var1, ItemStack var2) {
      if (var1 != 0 && var1 != 1) {
         if (var1 == 2) {
            return !ReforgerInventoryMenu.isTacZPistol(var2)
               && !ReforgerInventoryMenu.isRPG(var2)
               && !ReforgerInventoryMenu.isMortarItem(var2)
               && !ReforgerInventoryMenu.isKnife(var2);
         } else if (var1 == 3) {
            boolean var5 = ReforgerInventoryMenu.isExplosivesGrenade(var2);
            boolean var4 = ReforgerInventoryMenu.isRPG(var2) && !var0.getInventory().getItem(0).isEmpty() && !var0.getInventory().getItem(1).isEmpty();
            return !var5 && !var4;
         } else if (ReforgerInventoryMenu.isRPG(var2)) {
            boolean var3 = !var0.getInventory().getItem(0).isEmpty() && !var0.getInventory().getItem(1).isEmpty() && !var0.getInventory().getItem(3).isEmpty();
            return !var3;
         } else {
            return ReforgerInventoryMenu.isAnyWeaponOrRPGOrKnife(var2) && !ReforgerInventoryMenu.isKnife(var2);
         }
      } else {
         return !ReforgerInventoryMenu.isTacZMainWeapon(var2)
            && !ReforgerInventoryMenu.isTacZPistol(var2)
            && !ReforgerInventoryMenu.isRPG(var2)
            && !ReforgerInventoryMenu.isMortarItem(var2);
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.player instanceof ServerPlayer var2) {
         if (var0.phase == Phase.END) {
            if (!DEFERRED_BASE.isEmpty()) {
               tickDeferredBase(var2);
            }

            if (var2.tickCount % 4 == 0 && !RESPAWN_COOLDOWN_ENDS.isEmpty()) {
               tickAutoBase(var2);
            }

            if (var2.tickCount % 20 == 10 && (var2.isSpectator() || STUCK_SINCE.containsKey(var2.getUUID()))) {
               tickStuckSpectator(var2);
            }

            if (!var2.getOffhandItem().isEmpty()) {
               ItemStack var3 = var2.getOffhandItem().copy();
               var2.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
               if (!var2.getInventory().add(var3)) {
                  var2.drop(var3, false);
                  var2.displayClientMessage(Component.literal("§e[Инвентарь] Нет места: «" + var3.getHoverName().getString() + "» выпало из левой руки на землю."), false);
               }
            }

            List<ServerPacketHandler.ActiveBandageHeal> var22 = ServerPacketHandler.ACTIVE_BANDAGE_HEALS;
            if (!var22.isEmpty()) {
               long var4 = System.currentTimeMillis();

               for (ServerPacketHandler.ActiveBandageHeal var7 : var22) {
                  if (var7.playerUUID.equals(var2.getUUID())) {
                     long var8 = var4 - var7.startTimeMs;
                     if (var8 >= 10000L) {
                        ServerPacketHandler.healPartOnServer(var2, var7.partOrdinal, 0.0F, true);
                        var22.remove(var7);
                     } else if (var2.tickCount % 20 == 0) {
                        ServerPacketHandler.healPartOnServer(var2, var7.partOrdinal, 0.8F, false);
                     }
                  }
               }
            }

            if (var2.isAlive() && !var2.isSpectator() && var2.tickCount % 10 == 0 && FLPVBodyDamageSystem.hasBrokenLegs(var2)) {
               var2.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, false, true));
            }
         }

         if (var2.tickCount % 20 == 5) {
            rememberPlayMode(var2);
         }

         if (!FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
            if (var2.tickCount % 20 == 0) {
               boolean var24 = FLPVAuthStorage.isRegistered(var2.getGameProfile().getName());
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), new FLPVAuthStatusPacket(var24));
            }

            var2.setGameMode(GameType.SPECTATOR);
            UUID var25 = var2.getUUID();
            FLPVServerEvents.LockedPos var29 = spectatorLocks.get(var25);
            if (var29 == null) {
               var29 = new FLPVServerEvents.LockedPos(var2.getX(), var2.getY(), var2.getZ());
               spectatorLocks.put(var25, var29);
            }

            if (var2.getCamera() != var2) {
               var2.setCamera(var2);
            }

            double var33 = var2.getX() - var29.x;
            double var46 = var2.getY() - var29.y;
            double var57 = var2.getZ() - var29.z;
            if (var33 * var33 + var46 * var46 + var57 * var57 > 0.04) {
               var2.teleportTo(var2.serverLevel(), var29.x, var29.y, var29.z, var2.getYRot(), var2.getXRot());
               var2.setDeltaMovement(0.0, 0.0, 0.0);
            }
         } else if (var2.isSpectator() && !var2.hasPermissions(2)) {
            UUID var23 = var2.getUUID();
            FLPVServerEvents.LockedPos var28 = spectatorLocks.get(var23);
            if (var28 == null) {
               var28 = new FLPVServerEvents.LockedPos(var2.getX(), var2.getY(), var2.getZ());
               spectatorLocks.put(var23, var28);
            }

            if (var0.phase == Phase.END && var2.tickCount % 100 == 0) {
               preloadArrival(var2.serverLevel(), var28.x, var28.z);
            }

            if (var0.phase == Phase.END && var2.tickCount % 20 == 0 && RESPAWN_COOLDOWN_ENDS.containsKey(var23)) {
               FLPVServerEvents.LockedPos var5 = underCeiling(var2, var28);
               if (var5 != var28) {
                  var28 = var5;
                  spectatorLocks.put(var23, var5);
               }
            }

            if (var2.getCamera() != var2) {
               var2.setCamera(var2);
            }

            double var32 = var2.getX() - var28.x;
            double var45 = var2.getY() - var28.y;
            double var9 = var2.getZ() - var28.z;
            if (var32 * var32 + var45 * var45 + var9 * var9 > 0.04) {
               var2.teleportTo(var2.serverLevel(), var28.x, var28.y, var28.z, var2.getYRot(), var2.getXRot());
               var2.setDeltaMovement(0.0, 0.0, 0.0);
            }
         } else if (var0.phase == Phase.END) {
            spectatorLocks.remove(var2.getUUID());
         }

         if (var0.phase == Phase.END && FLPVVehicleTerminalManager.activeTerminalViewers.containsKey(var2.getUUID())) {
            FLPVVehicleTerminalManager.enforceViewerLock(var2);
         }

         if (var0.phase == Phase.END) {
            UUID var26 = var2.getUUID();
            int var30 = PLAYTIME_TICKS.compute(var26, (var0x, var1) -> var1 == null ? 1 : var1 + 1);
            if (var30 % 200 == 0) {
               FLPVUserDataManager.triggerSync(var2);
            }

            if (var30 % 100 == 0) {
               ServerNetworkHelper.sendStatsTo(var2);
            }

            if (!var2.isSpectator() && !var2.isCreative() && !quickSlotsSettled(var2)) {
               boolean var34 = true;

               for (int var39 = 0; var39 <= 8; var39++) {
                  ItemStack var47 = var2.getInventory().getItem(var39);
                  if (!var47.isEmpty() && quickSlotInvalid(var2, var39, var47)) {
                     var34 = false;
                     int var53 = -1;

                     for (int var58 = 9; var58 < 36; var58++) {
                        if (var2.getInventory().getItem(var58).isEmpty()) {
                           var53 = var58;
                           break;
                        }
                     }

                     if (var53 == -1) {
                        for (int var59 = 8; var59 >= 0; var59--) {
                           if (var59 != var39 && var2.getInventory().getItem(var59).isEmpty() && !quickSlotInvalid(var2, var59, var47)) {
                              var53 = var59;
                              break;
                           }
                        }
                     }

                     if (var53 != -1) {
                        var2.getInventory().setItem(var53, var47.copy());
                        var2.getInventory().setItem(var39, ItemStack.EMPTY);
                        var2.containerMenu.broadcastChanges();
                     }
                  }
               }

               quickSlotsRemember(var2, var34);
            }

            if (isPlayerKnocked(var2.getUUID())) {
               var2.getInventory().selected = 0;
               if (!(var2.getHealth() <= 0.0F) && var2.isAlive()) {
                  long var35 = knockedPlayers.getOrDefault(var2.getUUID(), 0L);
                  if (var35 > 0L && System.currentTimeMillis() >= var35) {
                     handlePlayerGiveUp(var2);
                  }
               } else {
                  handlePlayerGiveUp(var2);
               }
            } else if (isRidingIVVehicle(var2) && !var2.hasPermissions(2)) {
               ItemStack var36 = var2.getMainHandItem();
               if (isTaczGunItem(var36)) {
                  int var40 = -1;

                  for (int var48 = 0; var48 < 9; var48++) {
                     ItemStack var54 = var2.getInventory().getItem(var48);
                     if (var54.isEmpty() || !isTaczGunItem(var54)) {
                        var40 = var48;
                        break;
                     }
                  }

                  if (var40 != -1) {
                     var2.getInventory().selected = var40;
                  } else {
                     int var49 = var2.getInventory().getFreeSlot();
                     if (var49 != -1) {
                        var2.getInventory().setItem(var49, var36.copy());
                        var2.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                     }
                  }

                  var2.inventoryMenu.broadcastChanges();
                  var2.displayClientMessage(Component.literal("§c⛔ Запрещено держать оружие сидя в технике!"), true);
               }

               ItemStack var41 = var2.getOffhandItem();
               if (isTaczGunItem(var41)) {
                  int var50 = var2.getInventory().getFreeSlot();
                  if (var50 != -1) {
                     var2.getInventory().setItem(var50, var41.copy());
                     var2.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                  }

                  var2.inventoryMenu.broadcastChanges();
               }
            }

            if ((var2.tickCount + var2.getId()) % 5 == 0) {
               String var37 = EQUIPPED_PATCHES.get(var2.getUUID());

               for (int var42 = 0; var42 < var2.getInventory().getContainerSize(); var42++) {
                  syncArmorPatch(var2.getInventory().getItem(var42), var37);
               }

               String var43 = EQUIPPED_KNIVES.get(var2.getUUID());
               Item var51 = lrMeleeItem();

               for (int var55 = 0; var51 != null && var55 < var2.getInventory().getContainerSize(); var55++) {
                  ItemStack var60 = var2.getInventory().getItem(var55);
                  if (!var60.isEmpty() && var60.getItem() == var51) {
                     CompoundTag var10 = var60.getOrCreateTag();
                     if (var10.contains("MeleeWeaponId")) {
                        String var11 = var10.getString("MeleeWeaponId");
                        if (var43 != null && !var43.isEmpty()) {
                           String var12 = "cs2_wt:" + var43;
                           if (!var12.equals(var11)) {
                              var10.putString("MeleeWeaponId", var12);
                           }
                        } else if (var11.startsWith("cs2_wt:")) {
                           var10.putString("MeleeWeaponId", "lrtactical:dagger");
                        }
                     }
                  }
               }
            }
         }

         if (!var2.isSpectator()) {
            FLPVTeam var38 = FLPVTeams.teamOf(var2);
            MapBase var31;
            if (var38.isPlayable() && (var31 = getTeamBase(var38)) != null && !FLPVVehicleTerminalManager.activeTerminalViewers.containsKey(var2.getUUID())) {
               double var44 = var2.getX();
               double var56 = var2.getZ();
               if (var44 >= var31.minX() && var44 <= var31.maxX() && var56 >= var31.minZ() && var56 <= var31.maxZ()) {
                  double var62 = var2.getY();
                  if (var62 < 0.0) {
                     FLPVSpawns.SpawnPos var66 = FLPVSpawns.getBaseSpawn(var38.name());
                     double var13 = var66 != null ? var66.x() : var31.centerX();
                     double var15 = var66 != null ? var66.y() : 65.0;
                     double var17 = var66 != null ? var66.z() : var31.centerZ();
                     var2.teleportTo(var2.serverLevel(), var13, var15, var17, var2.getYRot(), var2.getXRot());
                     var2.setDeltaMovement(0.0, 0.0, 0.0);
                     var2.fallDistance = 0.0F;
                  }
               }
            }

            Entity var27;
            if ((var27 = var2.getVehicle()) != null) {
               try {
                  String var63 = var27.getClass().getName();
                  Object var52;
                  Object var61;
                  if (var63.equals("mcinterface1201.BuilderEntityLinkedSeat")
                     && (var61 = var27.getClass().getField("entity").get(var27)) != null
                     && (var52 = var61.getClass().getField("vehicleOn").get(var61)) != null) {
                     try {
                        UUID var64 = (UUID)var52.getClass().getField("uniqueUUID").get(var52);
                        FLPVTeam var67 = FLPVTeams.teamOf(var2);
                        if (var67.isPlayable()) {
                           VEHICLE_TEAMS.putIfAbsent(var64, var67);
                        }
                     } catch (Exception var19) {
                     }

                     Field var65 = var52.getClass().getField("allParts");
                     List var68 = (List)var65.get(var52);
                     if (var68 != null) {
                        for (Object var14 : var68) {
                           if (var14 != null && var14.getClass().getName().contains("PartGun")) {
                              try {
                                 Field var70 = var14.getClass().getField("firedThisTick");
                                 if (var70.getBoolean(var14)) {
                                    enterCombatForVehicle(var2);
                                    break;
                                 }
                              } catch (Exception var20) {
                              }
                           }
                        }
                     }
                  }
               } catch (Exception var21) {
               }
            }
         }
      }
   }

   private static Object[] buildSyncSnapshot(MinecraftServer var0, ArrayList<ServerPlayer> var1) {
      List<LeaderInfo> var2 = FLPVSquads.getLeadersInfo(var0);
      ArrayList<LeaderInfo> var3 = new ArrayList<>();

      for (ServerPlayer var5 : var1) {
         String var6 = "";

         try {
            FLPVRanks.Subdivision var7 = FLPVUnits.getUnit(var5.getUUID());
            var6 = var7 == FLPVRanks.Subdivision.NONE ? "" : var7.getTag();
         } catch (Throwable var23) {
         }

         if (var6 == null) {
            var6 = "";
         }

         boolean var27 = FLPVKits.isInMenu(var5.getUUID());
         boolean var8 = ServerPacketHandler.isVehicleFull(var5);
         boolean var9 = var5.isAlive() && !var5.isSpectator();
         var3.add(
            new LeaderInfo(var5.getUUID(), var5.getGameProfile().getName(), var5.getX(), var5.getZ(), FLPVTeams.teamOf(var5), var27, 0, var8, var9, var6)
         );
      }

      ArrayList<LeaderInfo> var24 = new ArrayList<>();
      ArrayList<LeaderInfo> var25 = new ArrayList<>();
      HashMap<String, List<LeaderInfo>> var26 = new HashMap<>();
      HashMap<String, List<LeaderInfo>> var28 = new HashMap<>();

      for (LeaderInfo var31 : var2) {
         String var10 = FLPVFriendlyFire.factionOf(var31.uuid());
         if (var10.startsWith("pmc:")) {
            var26.computeIfAbsent(var10, var0x -> new ArrayList<>()).add(var31);
         } else if (var31.team() == FLPVTeam.RED) {
            var24.add(var31);
         } else if (var31.team() == FLPVTeam.BLUE) {
            var25.add(var31);
         }
      }

      SquadLeadersSyncPacket var30 = new SquadLeadersSyncPacket(var24);
      SquadLeadersSyncPacket var32 = new SquadLeadersSyncPacket(var25);
      ArrayList<LeaderInfo> var33 = new ArrayList<>();
      ArrayList<LeaderInfo> var11 = new ArrayList<>();

      for (LeaderInfo var13 : var3) {
         String var14 = FLPVFriendlyFire.factionOf(var13.uuid());
         if (var14.startsWith("pmc:")) {
            var28.computeIfAbsent(var14, var0x -> new ArrayList<>()).add(var13);
         } else if (var13.team() == FLPVTeam.RED) {
            var33.add(var13);
         } else if (var13.team() == FLPVTeam.BLUE) {
            var11.add(var13);
         }
      }

      TeammatesSyncPacket var34 = new TeammatesSyncPacket(var33);
      TeammatesSyncPacket var35 = new TeammatesSyncPacket(var11);
      List var36 = collectVehiclesForTeam(var0, FLPVTeam.RED);
      List var15 = collectVehiclesForTeam(var0, FLPVTeam.BLUE);
      FLPVVehiclesSyncPacket var16 = new FLPVVehiclesSyncPacket(var36);
      FLPVVehiclesSyncPacket var17 = new FLPVVehiclesSyncPacket(var15);
      HashMap<String, SquadLeadersSyncPacket> var18 = new HashMap<>();
      HashMap<String, TeammatesSyncPacket> var19 = new HashMap<>();
      var26.forEach((var1x, var2x) -> var18.put(var1x, new SquadLeadersSyncPacket(var2x)));
      var28.forEach((var1x, var2x) -> var19.put(var1x, new TeammatesSyncPacket(var2x)));
      HashMap var20 = new HashMap();

      for (String var22 : pmcVehicleFactions()) {
         var20.put(var22, new FLPVVehiclesSyncPacket(vehiclesOfFaction(var22)));
      }

      return new Object[]{var30, var32, var34, var35, var16, var17, null, var18, var19, var20};
   }

   public static void enterCombatForVehicle(ServerPlayer var0) {
      Entity var1 = var0.getVehicle();
      if (var1 != null) {
         long var2 = System.currentTimeMillis();
         Long var4 = LAST_COMBAT_TIMES.get(var0.getUUID());
         if (var4 == null || var2 - var4 >= 1000L) {
            for (Entity var6 : var1.getPassengers()) {
               if (var6 instanceof ServerPlayer var7) {
                  LAST_COMBAT_TIMES.put(var7.getUUID(), var2);
               }
            }

            try {
               String var9 = var1.getClass().getName();
               Object var8;
               Field var17;
               Object var18;
               Field var19;
               if (var9.equals("mcinterface1201.BuilderEntityLinkedSeat")
                  && (var8 = (var19 = var1.getClass().getField("entity")).get(var1)) != null
                  && (var18 = (var17 = var8.getClass().getField("vehicleOn")).get(var8)) != null) {
                  for (Entity var11 : var0.serverLevel().getAllEntities()) {
                     Object var12;
                     if (var11 != null
                        && var11.getClass().getName().equals("mcinterface1201.BuilderEntityLinkedSeat")
                        && (var12 = var19.get(var11)) != null
                        && var17.get(var12) == var18) {
                        for (Entity var14 : var11.getPassengers()) {
                           if (var14 instanceof ServerPlayer var15) {
                              LAST_COMBAT_TIMES.put(var15.getUUID(), var2);
                           }
                        }
                     }
                  }
               }
            } catch (Exception var16) {
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         if (var2.isCreative() || var2.isSpectator()) {
            return;
         }

         if (FLPVKnockState.isFinalizingDeath(var2.getUUID())) {
            return;
         }

         if (isSpawnProtected(var2.getUUID())) {
            var0.setCanceled(true);
            return;
         }

         LAST_COMBAT_TIMES.put(var2.getUUID(), System.currentTimeMillis());
         enterCombatForVehicle(var2);
         PvPManager.enterCombat(var2.getUUID());
         FLPVServerEvents.AttackerInfo var3 = resolveAttackerInfo(var0.getSource());
         if (var3 != null) {
            noteAttacker(var2, var3.uuid(), var3.type());
            PvPManager.enterCombat(var3.uuid());
            LAST_COMBAT_TIMES.put(var3.uuid(), System.currentTimeMillis());
            ServerPlayer var4 = var2.server.getPlayerList().getPlayer(var3.uuid());
            if (var4 != null) {
               enterCombatForVehicle(var4);
               if (FLPVFriendlyFire.blocked(var2, var4)) {
                  var0.setCanceled(true);
                  return;
               }

               FLPVPvpMode.onPvpHit(var2, var4);
            }
         }

         if (FLPVCombatDamagePipeline.handleLivingHurt(var2, var0)) {
            return;
         }
      }
   }

   @SubscribeEvent
   public static void onEntityHurtByGun(Pre var0) {
      if (var0.getAttacker() != null && FLPVLoginShield.active(var0.getAttacker().getUUID())) {
         var0.setCanceled(true);
      } else if (!MtsProjectileCompat.handleTaczGunHit(var0)) {
         if (var0.getHurtEntity() instanceof ServerPlayer var2) {
            if (var2.isCreative() || var2.isSpectator()) {
               var0.setCanceled(true);
               return;
            }

            if (isSpawnProtected(var2.getUUID())) {
               var0.setCanceled(true);
               return;
            }

            LAST_COMBAT_TIMES.put(var2.getUUID(), System.currentTimeMillis());
            enterCombatForVehicle(var2);
            PvPManager.enterCombat(var2.getUUID());
            LivingEntity var3 = var0.getAttacker();
            if (var3 instanceof ServerPlayer var4) {
               LAST_COMBAT_TIMES.put(var4.getUUID(), System.currentTimeMillis());
               enterCombatForVehicle(var4);
               PvPManager.enterCombat(var4.getUUID());
               if (FLPVFriendlyFire.blocked(var2, var4)) {
                  var0.setCanceled(true);
                  return;
               }

               noteAttacker(var2, var4.getUUID(), FLPVServerEvents.KillType.REGULAR);
               UUID var5 = downer(var2);
               if (var5 == null || var5.equals(var4.getUUID())) {
                  FLPVDeathCause.noteGun(var2, var4, var0.getGunId(), var0.isHeadShot());
               }

               FLPVPvpMode.onPvpHit(var2, var4);
            } else if (downer(var2) == null) {
               FLPVDeathCause.noteGun(var2, var3, var0.getGunId(), var0.isHeadShot());
            }

            if (!var2.level().isClientSide() && var0.getBullet() != null) {
               FLPVCombatDamagePipeline.handleGunHit(var2, var0);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onGunShoot(GunShootEvent var0) {
      if (var0.getShooter() instanceof Player var2) {
         if (isPlayerKnocked(var2.getUUID())
            || isRidingIVVehicle(var2) && !var2.hasPermissions(2)
            || FLPVKpz.handsTied(var2)
            || FLPVCrateEntity.carriedBy(var2)
            || FLPVLoginShield.active(var2.getUUID())) {
            var0.setCanceled(true);
            return;
         }

         if (var2 instanceof ServerPlayer var3) {
            LAST_COMBAT_TIMES.put(var3.getUUID(), System.currentTimeMillis());
            enterCombatForVehicle(var3);
            removeSpawnProtection(var3.getUUID());
         }
      }
   }

   public static boolean isRidingIVVehicle(Player var0) {
      return FLPVUtils.isRidingIVVehicle(var0);
   }

   public static boolean isTaczGunItem(ItemStack var0) {
      return FLPVUtils.isTaczGunItem(var0);
   }

   private static boolean isCorpseClass(Class<?> var0) {
      return CORPSE_CLASSES.computeIfAbsent(var0, var0x -> var0x.getName().contains("com.playercorpses"));
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      boolean var1 = false;
      if (var0.phase == Phase.END) {
         MinecraftServer var4 = ServerLifecycleHooks.getCurrentServer();
         if (var4 != null) {
            if (var4.getTickCount() % 20 == 3) {
               try {
                  tickDeadTooLong(var4);
               } catch (Throwable var35) {
                  FLPV.LOGGER.warn("[FLPV] forced respawn failed", var35);
               }
            }

            try {
               FLPVPromotion.serverTick(var4);
            } catch (Throwable var34) {
               FLPVPromotion.tickFailed(var34);
            }

            FLPVKnockState.cancelEnemyRevives(var4);
            if (var4.getTickCount() % 20 == 9) {
               keepDownedKillCredit(var4);
            }

            FLPVBuild.tickConstruction(var4);
            FLPVDeadPlayerLootManager.tick();
            if (var4.getTickCount() % 40 == 0) {
               ArrayList<Entity> var5 = new ArrayList<>();

               for (ServerLevel var7 : var4.getAllLevels()) {
                  for (Entity var9 : var7.getAllEntities()) {
                     if (var9 != null
                        && var9.isAlive()
                        && (isCorpseClass(var9.getClass()) || var9 instanceof RagdollEntity var10 && var10.isCorpse() && !var10.isBot())) {
                        var5.add(var9);
                     }
                  }
               }

               for (Entity var47 : var5) {
                  var47.discard();
               }
            }

            FLPVTabList.tick(var4);
            FLPVSupply.tick(var4);
            FLPVUralSupplyManager.tickServerOps(var4);
            if (FLPVServerSupplyPoints.tick(var4)) {
               ServerNetworkHelper.sendSupplyPointsToAll(var4);
            }

            FLPVTeamLeaderManager.tick(var4);
            FLPVVehicleTerminalManager.tick(var4);
            FLPVVehicleResupplyCompat.tickResupplies(var4);
            FLPVVehicleAutoHeal.tick(var4);
            PvPManager.tick(var4);
            FLPVAirstrike.tick(var4);
            if (var4.getTickCount() % 20 == 0 && currentGameState != FLPVServerEvents.GameState.NONE) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplySyncPacket(FLPVSupply.snapshot()));
               HashSet var37 = new HashSet();

               for (ServerPlayer var48 : var4.getPlayerList().getPlayers()) {
                  EntityVehicleF_Physics var53 = MtsVehicleSpawnCompat.getRiddenVehicle(var48);
                  if (var53 != null && !var53.outOfHealth) {
                     ServerPlayer var61 = null;
                     if (var53.allParts != null) {
                        for (APart var11 : var53.allParts) {
                           if (var11 instanceof PartSeat var12 && var12.placementDefinition.isController && var12.rider != null) {
                              ServerPlayer var13 = var4.getPlayerList().getPlayer(var12.rider.getID());
                              if (var13 != null && !var13.isSpectator() && var13.isAlive()) {
                                 var61 = var13;
                                 break;
                              }
                           }
                        }
                     }

                     if (var61 != null && var61.getUUID().equals(var48.getUUID())) {
                        FLPVTeam var70 = FLPVTeams.teamOf(var61);
                        if (var70.isPlayable()) {
                           boolean var79 = false;
                           if (var53.allParts != null) {
                              for (APart var92 : var53.allParts) {
                                 if (var92 instanceof PartSeat var14 && var14.rider != null && !var14.rider.getID().equals(var61.getUUID())) {
                                    ServerPlayer var15 = var4.getPlayerList().getPlayer(var14.rider.getID());
                                    if (var15 != null && var15.isAlive() && !var15.isSpectator()) {
                                       FLPVTeam var16 = FLPVTeams.teamOf(var15);
                                       if (var16 == var70) {
                                          var79 = true;
                                          break;
                                       }
                                    }
                                 }
                              }
                           }

                           if (var79) {
                              var37.add(var61.getUUID());
                              int var85 = TRANSPORTING_SECONDS.getOrDefault(var61.getUUID(), 0) + 1;
                              if (var85 >= 50) {
                                 TRANSPORTING_SECONDS.put(var61.getUUID(), 0);
                                 int var93 = FLPVLevels.getXpVehicleTransport();
                                 FLPVLevels.addLevel(var61.getUUID(), var93, "Перевозка своих");
                              } else {
                                 TRANSPORTING_SECONDS.put(var61.getUUID(), var85);
                              }
                           }
                        }
                     }
                  }
               }

               TRANSPORTING_SECONDS.keySet().removeIf(var1x -> !var37.contains(var1x));
               if (!VEHICLE_TEAMS.isEmpty()) {
                  for (ServerLevel var49 : var4.getAllLevels()) {
                     for (Entity var62 : var49.getAllEntities()) {
                        if (getMtsVehicleFromEntity(var62) instanceof EntityVehicleF_Physics var80) {
                           UUID var86 = var80.uniqueUUID;
                           if (var80.outOfHealth && VEHICLE_TEAMS.containsKey(var86)) {
                              if (currentGameState != FLPVServerEvents.GameState.RUNNING) {
                                 VEHICLE_TEAMS.remove(var86);
                              } else {
                                 VEHICLE_TEAMS.remove(var86);
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (++tpsSyncTickCounter % 20 == 0) {
               long[] var38 = var4.tickTimes;
               long var44 = 0L;

               for (long var81 : var38) {
                  var44 += var81;
               }

               double var56 = (double)var44 / var38.length * 1.0E-6;
               double var73 = var56 > 0.0 ? Math.min(20.0, 1000.0 / var56) : 20.0;
               FLPVTpsSyncPacket var87 = new FLPVTpsSyncPacket(var73, var56);

               for (ServerPlayer var99 : var4.getPlayerList().getPlayers()) {
                  if (var99.hasPermissions(2)) {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var99), var87);
                  }
               }
            }

            long var39 = System.currentTimeMillis();

            for (Entry var57 : ServerVoiceChatHandler.LAST_MIC_PACKET.entrySet()) {
               UUID var64 = (UUID)var57.getKey();
               long var74 = (Long)var57.getValue();
               if (var39 - var74 > 600L) {
                  ServerVoiceChatHandler.LAST_MIC_PACKET.remove(var64);
                  Set<UUID> var88 = ServerVoiceChatHandler.ACTIVE_RECEIVERS.remove(var64);
                  Set<GlobalPos> var95 = ServerVoiceChatHandler.ACTIVE_SPEAKERS.remove(var64);
                  ServerPlayer var100 = var4.getPlayerList().getPlayer(var64);
                  if (var100 != null) {
                     WalkieTalkieUtil.playLocalWalkieTalkieSound(
                        var100.level(),
                        var100.getX(),
                        var100.getY(),
                        var100.getZ(),
                        (SoundEvent)FLPVSoundEvents.OFF_SOUND_EVENT.get(),
                        SoundSource.PLAYERS,
                        0.5F,
                        1.0F
                     );
                  }

                  if (var88 != null) {
                     for (UUID var110 : var88) {
                        EntityAudioChannel var18 = ServerVoiceChatHandler.LEAK_CHANNELS.get(var110);
                        if (var18 != null && !var18.isClosed()) {
                           var18.flush();
                        }

                        ServerPlayer var17;
                        if ((var17 = var4.getPlayerList().getPlayer(var110)) != null && var100 != null && ServerVoiceChatHandler.canReceiveTransmission(var100, var17)
                           )
                         {
                           WalkieTalkieUtil.playWalkieTalkieSoundToPlayer(
                              var17, (SoundEvent)FLPVSoundEvents.OFF_SOUND_EVENT.get(), SoundSource.PLAYERS, 0.5F, 1.0F
                           );
                        }
                     }
                  }

                  if (var95 != null) {
                     for (GlobalPos var111 : var95) {
                        ServerLevel var115 = var4.getLevel(var111.dimension());
                        if (var115 != null) {
                           BlockPos var119 = var111.pos();
                           WalkieTalkieUtil.playLocalWalkieTalkieSound(
                              var115,
                              var119.getX() + 0.5,
                              var119.getY() + 0.5,
                              var119.getZ() + 0.5,
                              (SoundEvent)FLPVSoundEvents.OFF_SOUND_EVENT.get(),
                              SoundSource.RECORDS,
                              0.5F,
                              1.0F
                           );
                        }
                     }
                  }
               }
            }

            ServerNetworkHelper.tickQueue(var4);
            if (var4.getTickCount() % 20 == 0) {
               FLPVReports.tick(var4);
            }

            FLPVAreas.tick(var4);
            tickMapRenderer();
         }

         ArrayList<ServerPlayer> var40 = new ArrayList<>();

         for (ServerPlayer var51 : var4.getPlayerList().getPlayers()) {
            if (FLPVTeams.teamOf(var51).isPlayable()) {
               var40.add(var51);
            }
         }

         int var46 = var4.getTickCount();
         ArrayList<ServerPlayer> var52 = new ArrayList<>();

         for (ServerPlayer var65 : var40) {
            int var75 = Math.abs(var65.getUUID().hashCode()) % 10;
            if (var46 % 10 == var75) {
               var52.add(var65);
            }
         }

         if (!var52.isEmpty()) {
            if (syncSnap == null || var46 - syncSnapTick >= 4 || var46 < syncSnapTick) {
               syncSnap = buildSyncSnapshot(var4, var40);
               syncSnapTick = var46;
            }

            Object[] var59 = syncSnap;
            SquadLeadersSyncPacket var66 = (SquadLeadersSyncPacket)var59[0];
            SquadLeadersSyncPacket var76 = (SquadLeadersSyncPacket)var59[1];
            TeammatesSyncPacket var82 = (TeammatesSyncPacket)var59[2];
            TeammatesSyncPacket var89 = (TeammatesSyncPacket)var59[3];
            FLPVVehiclesSyncPacket var96 = (FLPVVehiclesSyncPacket)var59[4];
            FLPVVehiclesSyncPacket var101 = (FLPVVehiclesSyncPacket)var59[5];
            Object var106 = null;
            FLPVVehiclesSyncPacket var112 = (FLPVVehiclesSyncPacket)var59[6];
            Map<String, SquadLeadersSyncPacket> var116 = (Map<String, SquadLeadersSyncPacket>)var59[7];
            Map<String, TeammatesSyncPacket> var120 = (Map<String, TeammatesSyncPacket>)var59[8];
            Map<String, FLPVVehiclesSyncPacket> var19 = (Map<String, FLPVVehiclesSyncPacket>)var59[9];

            for (ServerPlayer var21 : var52) {
               FLPVTeam var22 = FLPVTeams.teamOf(var21);
               String var23 = FLPVFriendlyFire.factionOf(var21.getUUID());
               if (!var23.startsWith("pmc:") || var22 != FLPVTeam.RED && var22 != FLPVTeam.BLUE) {
                  if (var22 == FLPVTeam.RED) {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var66);
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var82);
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var96);
                  } else if (var22 == FLPVTeam.BLUE) {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var76);
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var89);
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var101);
                  } else if (var22 == FLPVTeam.ADM || var21.hasPermissions(2)) {
                     if (var112 == null) {
                        var106 = collectVehiclesForTeam(var4, FLPVTeam.ADM);
                        var112 = new FLPVVehiclesSyncPacket((List<FLPVVehiclesSyncPacket.VehicleData>)var106);
                        var59[6] = var112;
                     }

                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var112);
                  }
               } else {
                  SquadLeadersSyncPacket var24 = var116.getOrDefault(var23, new SquadLeadersSyncPacket(new ArrayList<>()));
                  TeammatesSyncPacket var25 = var120.getOrDefault(var23, new TeammatesSyncPacket(new ArrayList<>()));
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var24);
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var21), var25);
                  FLPVNetwork.CHANNEL
                     .send(PacketDistributor.PLAYER.with(() -> var21), var19.getOrDefault(var23, new FLPVVehiclesSyncPacket(new ArrayList<>())));
               }
            }
         }

         long var2;
         if ((var2 = System.currentTimeMillis()) - lastPrune >= 1000L) {
            lastPrune = var2;
            List<UUID> var60 = FLPVMarkers.pruneExpired();
            if (!var60.isEmpty()) {
               for (UUID var77 : var60) {
                  FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new MarkerRemovePacket(var77));
                  FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new LineRemovePacket(var77));
               }
            }

            if ((var4 = ServerLifecycleHooks.getCurrentServer()) != null) {
               if (currentGameState == FLPVServerEvents.GameState.RUNNING) {
                  ArrayList<CapturePoint> var68 = new ArrayList<>(FLPVServerPoints.all());
                  boolean var78 = false;
                  List<ServerPlayer> var83 = var4.getPlayerList().getPlayers();

                  for (CapturePoint var97 : var68) {
                     int var102 = 0;
                     int var108 = 0;

                     for (ServerPlayer var117 : var83) {
                        double var122;
                        double var125;
                        double var128;
                        FLPVTeam var133;
                        if (var117.isAlive()
                           && !var117.isSpectator()
                           && !isPlayerKnocked(var117.getUUID())
                           && (var133 = FLPVTeams.teamOf(var117)).isPlayable()
                           && (var122 = var117.getX() - var97.x()) * var122 + (var125 = var117.getZ() - var97.z()) * var125
                              <= (var128 = var97.radius()) * var128) {
                           CapturePoint.Owner var121 = var133 == FLPVTeam.RED ? CapturePoint.Owner.RED : CapturePoint.Owner.BLUE;
                           if (CapturePoint.isLockedFor(var97, var121, FLPVServerPoints.all())) {
                              notifyLockedPoint(var117, var97);
                           } else if (var133 == FLPVTeam.RED) {
                              var102++;
                           } else if (var133 == FLPVTeam.BLUE) {
                              var108++;
                           }
                        }
                     }

                     char var114 = var97.letter();
                     double var118 = captureProgress.getOrDefault(var114, 0.0);
                     CapturePoint.Owner var123 = capturingTeamMap.getOrDefault(var114, CapturePoint.Owner.NEUTRAL);
                     boolean var124 = false;
                     CapturePoint.Owner var126 = var97.owner();
                     int var127 = var102 - var108;
                     if (var127 > 0) {
                        if (var97.owner() == CapturePoint.Owner.RED) {
                           if (var118 > 0.0 && (var118 = Math.max(0.0, var118 - 1.5)) == 0.0) {
                              var123 = CapturePoint.Owner.NEUTRAL;
                           }
                        } else {
                           var124 = true;
                           if (var123 != CapturePoint.Owner.RED) {
                              var123 = CapturePoint.Owner.RED;
                              var118 = 0.0;
                           }

                           double var132 = 1.0 + (var127 - 1) * 0.25;
                           if ((var118 += var132) >= 100.0) {
                              var118 = 0.0;
                              var123 = CapturePoint.Owner.NEUTRAL;
                              var124 = false;
                              var126 = var97.owner() == CapturePoint.Owner.BLUE ? CapturePoint.Owner.NEUTRAL : CapturePoint.Owner.RED;
                              FLPVServerPoints.setOwner(var114, var126, false, 0, CapturePoint.Owner.NEUTRAL);
                              FLPVSupply.resetPoint(var114);
                              updateTicketBars();
                              ServerNetworkHelper.sendEconomyToAll(var4);
                              var78 = true;
                              int var134 = FLPVLevels.getXpPointCapture();
                              String var135 = var126 == CapturePoint.Owner.RED ? "Захват точки" : "Нейтрализация точки";

                              for (ServerPlayer var137 : var83) {
                                 if (FLPVTeams.teamOf(var137) == FLPVTeam.RED && !var137.isSpectator() && var137.isAlive()) {
                                    double var138 = var137.getX() - var97.x();
                                    double var139 = var137.getZ() - var97.z();
                                    if (var138 * var138 + var139 * var139 <= var97.radius() * var97.radius()) {
                                       FLPVLevels.addLevel(var137.getUUID(), var134, var135);
                                    }
                                 }
                              }
                           }
                        }
                     } else if (var127 < 0) {
                        int var129 = -var127;
                        if (var97.owner() == CapturePoint.Owner.BLUE) {
                           if (var118 > 0.0 && (var118 = Math.max(0.0, var118 - 1.5)) == 0.0) {
                              var123 = CapturePoint.Owner.NEUTRAL;
                           }
                        } else {
                           var124 = true;
                           if (var123 != CapturePoint.Owner.BLUE) {
                              var123 = CapturePoint.Owner.BLUE;
                              var118 = 0.0;
                           }

                           double var131 = 1.0 + (var129 - 1) * 0.25;
                           if ((var118 += var131) >= 100.0) {
                              var118 = 0.0;
                              var123 = CapturePoint.Owner.NEUTRAL;
                              var124 = false;
                              var126 = var97.owner() == CapturePoint.Owner.RED ? CapturePoint.Owner.NEUTRAL : CapturePoint.Owner.BLUE;
                              FLPVServerPoints.setOwner(var114, var126, false, 0, CapturePoint.Owner.NEUTRAL);
                              FLPVSupply.resetPoint(var114);
                              updateTicketBars();
                              ServerNetworkHelper.sendEconomyToAll(var4);
                              var78 = true;
                              int var26 = FLPVLevels.getXpPointCapture();
                              String var27 = var126 == CapturePoint.Owner.BLUE ? "Захват точки" : "Нейтрализация точки";

                              for (ServerPlayer var29 : var83) {
                                 if (FLPVTeams.teamOf(var29) == FLPVTeam.BLUE && !var29.isSpectator() && var29.isAlive()) {
                                    double var30 = var29.getX() - var97.x();
                                    double var32 = var29.getZ() - var97.z();
                                    if (var30 * var30 + var32 * var32 <= var97.radius() * var97.radius()) {
                                       FLPVLevels.addLevel(var29.getUUID(), var26, var27);
                                    }
                                 }
                              }
                           }
                        }
                     } else if (var102 > 0) {
                        var124 = true;
                     } else if (var118 > 0.0) {
                        if ((var118 = Math.max(0.0, var118 - 1.0)) == 0.0) {
                           var123 = CapturePoint.Owner.NEUTRAL;
                        }

                        var124 = var118 > 0.0;
                     }

                     captureProgress.put(var114, var118);
                     capturingTeamMap.put(var114, var123);
                     int var130 = (int)Math.round(var118);
                     if (var124 != var97.capturing() || var130 != var97.progress() || var126 != var97.owner() || var123 != var97.capturingTeam()) {
                        FLPVServerPoints.setOwner(var114, var126, var124, var130, var123);
                        var78 = true;
                     }
                  }

                  if (var78) {
                     ServerNetworkHelper.sendPointsToAll(var4);
                  }

                  if (++scoreAccumulatorSeconds >= 30) {
                     scoreAccumulatorSeconds = 0;
                     byte var91 = 0;
                     byte var98 = 0;

                     for (CapturePoint var109 : FLPVServerPoints.all()) {
                        if (var109.owner() == CapturePoint.Owner.RED) {
                           var91 += 10;
                        } else if (var109.owner() == CapturePoint.Owner.BLUE) {
                           var98 += 10;
                        }
                     }

                     if (var91 > 0) {
                        FLPVServerData.addRedScore(var91);
                     }

                     if (var98 > 0) {
                        FLPVServerData.addBlueScore(var98);
                     }

                     if (var91 > 0 || var98 > 0) {
                        ServerNetworkHelper.sendScoresToAll(var4);
                     }
                  }
               }
            }
         }
      }
   }

   public static List<FLPVVehiclesSyncPacket.VehicleData> collectVehiclesForTeam(MinecraftServer var0, FLPVTeam var1) {
      if (var0 != null && var1 != null) {
         for (ServerLevel var3 : var0.getAllLevels()) {
            try {
               WrapperWorld var4 = WrapperWorld.getWrapperFor(var3);
               if (var4 != null) {
                  ConcurrentLinkedQueue<EntityVehicleF_Physics> var5 = var4.getEntitiesOfType(EntityVehicleF_Physics.class);
                  if (var5 != null) {
                     for (EntityVehicleF_Physics var7 : var5) {
                        if (var7 != null && var7.uniqueUUID != null) {
                           if (var7.outOfHealth || !var7.isValid) {
                              PERSISTENT_TRACKED_VEHICLES.remove(var7.uniqueUUID);
                              SERVER_VEHICLE_TEAM_MAP.remove(var7.uniqueUUID);
                              SERVER_VEHICLE_FACTION_MAP.remove(var7.uniqueUUID);
                           } else if (var7.position != null) {
                              ArrayList<UUID> var8 = new ArrayList<>();
                              if (var7.rider != null && var7.rider.getID() != null) {
                                 var8.add(var7.rider.getID());
                              }

                              if (var7.allParts != null) {
                                 for (APart var10 : var7.allParts) {
                                    if (var10 != null && var10.rider != null && var10.rider.getID() != null) {
                                       var8.add(var10.rider.getID());
                                    }
                                 }
                              }

                              boolean var29 = false;
                              boolean var30 = false;
                              int var11 = 0;
                              int var12 = 0;
                              boolean var13 = false;
                              boolean var14 = false;

                              for (UUID var16 : var8) {
                                 ServerPlayer var17 = var0.getPlayerList().getPlayer(var16);
                                 FLPVTeam var18 = var17 != null ? FLPVTeams.teamOf(var17) : null;
                                 if (var18 == FLPVTeam.RED) {
                                    var29 = true;
                                    if (FLPVTeamLeaderManager.isTeamLeader(var16)) {
                                       var13 = true;
                                    }

                                    if (var11 == 0) {
                                       int var19 = FLPVSquads.getSquadNumber(var16);
                                       UUID var20 = FLPVSquads.getLeaderUuid(var16);
                                       if (var16.equals(var20) && var19 > 0) {
                                          var11 = var19;
                                       }
                                    }
                                 } else if (var18 == FLPVTeam.BLUE) {
                                    var30 = true;
                                    if (FLPVTeamLeaderManager.isTeamLeader(var16)) {
                                       var14 = true;
                                    }

                                    if (var12 == 0) {
                                       int var35 = FLPVSquads.getSquadNumber(var16);
                                       UUID var37 = FLPVSquads.getLeaderUuid(var16);
                                       if (var16.equals(var37) && var35 > 0) {
                                          var12 = var35;
                                       }
                                    }
                                 }
                              }

                              FLPVVehicleCategory var31 = FLPVVehicleCategory.resolve(var7);
                              String var32 = "Техника";
                              if (var7.subDefinition != null && var7.subDefinition.name != null && !var7.subDefinition.name.isBlank()) {
                                 var32 = var7.subDefinition.name;
                              } else if (var7.definition != null && ((JSONVehicle)var7.definition).systemName != null) {
                                 var32 = ((JSONVehicle)var7.definition).systemName;
                              }

                              float var33 = var7.orientation != null && var7.orientation.angles != null ? (float)var7.orientation.angles.y : 0.0F;
                              FLPVTeam var34 = SERVER_VEHICLE_TEAM_MAP.get(var7.uniqueUUID);
                              String var36 = SERVER_VEHICLE_FACTION_MAP.getOrDefault(var7.uniqueUUID, "");
                              HashSet var38 = new HashSet();

                              for (UUID var22 : var8) {
                                 if (var0.getPlayerList().getPlayer(var22) != null) {
                                    String var23 = FLPVFriendlyFire.factionOf(var22);
                                    if (!var23.isEmpty()) {
                                       var38.add(var23);
                                    }
                                 }
                              }

                              if (var38.size() == 1) {
                                 String var39 = (String)var38.iterator().next();
                                 var36 = var39.startsWith("pmc:") ? var39 : "";
                                 SERVER_VEHICLE_FACTION_MAP.put(var7.uniqueUUID, var36);
                              }

                              byte var40 = 2;
                              int var41 = 0;
                              boolean var42 = false;
                              if (var29 && !var30) {
                                 var34 = FLPVTeam.RED;
                                 SERVER_VEHICLE_TEAM_MAP.put(var7.uniqueUUID, FLPVTeam.RED);
                                 var40 = 0;
                                 var41 = var11;
                                 var42 = var13;
                              } else if (var30 && !var29) {
                                 var34 = FLPVTeam.BLUE;
                                 SERVER_VEHICLE_TEAM_MAP.put(var7.uniqueUUID, FLPVTeam.BLUE);
                                 var40 = 0;
                                 var41 = var12;
                                 var42 = var14;
                              } else if (!var29 && !var30) {
                                 var40 = 2;
                              }

                              if (var34 != null) {
                                 FLPVServerEvents.TrackedVehicle var24 = new FLPVServerEvents.TrackedVehicle(
                                    var7.uniqueUUID,
                                    var7.position.x,
                                    var7.position.y,
                                    var7.position.z,
                                    var33,
                                    var31.ordinal(),
                                    var40,
                                    var32,
                                    var41,
                                    var42,
                                    var8,
                                    var34
                                 );
                                 var24.faction = var36;
                                 PERSISTENT_TRACKED_VEHICLES.put(var7.uniqueUUID, var24);
                              }
                           }
                        }
                     }
                  }
               }
            } catch (Throwable var25) {
            }
         }

         ArrayList var26 = new ArrayList();

         for (FLPVServerEvents.TrackedVehicle var28 : PERSISTENT_TRACKED_VEHICLES.values()) {
            if (var28 != null && (var1 == FLPVTeam.ADM || var28.team == var1 && !var28.faction.startsWith("pmc:"))) {
               var26.add(vehicleData(var28));
            }
         }

         return var26;
      } else {
         return List.of();
      }
   }

   private static FLPVVehiclesSyncPacket.VehicleData vehicleData(FLPVServerEvents.TrackedVehicle var0) {
      return new FLPVVehiclesSyncPacket.VehicleData(
         var0.id, var0.x, var0.y, var0.z, var0.yaw, var0.categoryOrdinal, var0.stateOrdinal, var0.name, var0.leaderSquadNum, var0.isSideLeader, var0.riders
      );
   }

   public static List<FLPVVehiclesSyncPacket.VehicleData> vehiclesOfFaction(String var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null && var0.startsWith("pmc:")) {
         for (FLPVServerEvents.TrackedVehicle var3 : PERSISTENT_TRACKED_VEHICLES.values()) {
            if (var3 != null && var0.equals(var3.faction)) {
               var1.add(vehicleData(var3));
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   private static Set<String> pmcVehicleFactions() {
      HashSet var0 = new HashSet();

      for (FLPVServerEvents.TrackedVehicle var2 : PERSISTENT_TRACKED_VEHICLES.values()) {
         if (var2 != null && var2.faction.startsWith("pmc:")) {
            var0.add(var2.faction);
         }
      }

      return var0;
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent var0) {
      ScreenshotCommand.register(var0.getDispatcher());
      var0.getDispatcher()
         .register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("adminpanel").requires(var0x -> var0x.hasPermission(2))).executes(var0x -> {
            ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
            FLPVAdminManager.openAdminPanel(var1x);
            return 1;
         }));
      var0.getDispatcher()
         .register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ap").requires(var0x -> var0x.hasPermission(2))).executes(var0x -> {
            ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
            FLPVAdminManager.openAdminPanel(var1x);
            return 1;
         }));
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("report").executes(var0x -> {
         ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();

         try {
            if (FLPVReports.isAdmin(var1x)) {
               FLPVReports.openForAdmin(var1x);
            } else {
               FLPVReports.openForPlayer(var1x);
            }
         } catch (Throwable var3x) {
            FLPV.LOGGER.error("FrontPole: /report failed", var3x);
            var1x.sendSystemMessage(Component.literal("§cОшибка открытия обращений."));
         }

         return 1;
      }));
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("ticket").executes(var0x -> {
         ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();

         try {
            if (FLPVReports.isAdmin(var1x)) {
               FLPVReports.openForAdmin(var1x);
            } else {
               FLPVReports.openForPlayer(var1x);
            }
         } catch (Throwable var3x) {
            FLPV.LOGGER.error("FrontPole: /ticket failed", var3x);
            var1x.sendSystemMessage(Component.literal("§cОшибка открытия обращений."));
         }

         return 1;
      }));
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("hidesc").executes(var0x -> 1));
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("showsc").executes(var0x -> 1));
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("sc").executes(var0x -> 1));
      FLPVEconomyCommands.register(var0.getDispatcher());
      FLPVWipe.register(var0.getDispatcher());
      FLPVWipe.registerLaunch(var0.getDispatcher());
      FLPVCommandRoles.register(var0.getDispatcher());
      FLPVSchematicCommands.register(var0.getDispatcher());
      FLPVIndustryCommands.register(var0.getDispatcher());
      FLPVHaulCommands.register(var0.getDispatcher());
      FLPVSupplier.register(var0.getDispatcher());
      FLPVBank.register(var0.getDispatcher());
      FLPVGunSkins.register(var0.getDispatcher());
      FLPVGunKeep.register(var0.getDispatcher());
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("givecoins").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  Commands.argument("player", EntityArgument.player())
                     .then(
                        Commands.argument("amount", IntegerArgumentType.integer(1))
                           .executes(
                              var0x -> {
                                 ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                 int var2x = IntegerArgumentType.getInteger(var0x, "amount");
                                 FLPVUserDataManager.UserData var3x = FLPVUserDataManager.getUserData(var1x.getUUID(), var1x.getGameProfile().getName());
                                 if (var3x != null) {
                                    var3x.coins += var2x;
                                    FLPVUserDataManager.saveUserData(var1x.getUUID(), var3x);
                                    FLPVUserDataManager.triggerSync(var1x);
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal("§a[Экономика] Выдано " + var2x + " монет игроку " + var1x.getGameProfile().getName()), true
                                       );
                                    var1x.sendSystemMessage(Component.literal("§a[Экономика] Вам начислено " + var2x + " монет!"));
                                 }

                                 return 1;
                              }
                           )
                     )
               )
         );
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("coins")
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("give").requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.argument("amount", IntegerArgumentType.integer(1))
                                 .executes(
                                    var0x -> {
                                       ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                       int var2x = IntegerArgumentType.getInteger(var0x, "amount");
                                       FLPVUserDataManager.UserData var3x = FLPVUserDataManager.getUserData(var1x.getUUID(), var1x.getGameProfile().getName());
                                       if (var3x != null) {
                                          var3x.coins += var2x;
                                          FLPVUserDataManager.saveUserData(var1x.getUUID(), var3x);
                                          FLPVUserDataManager.triggerSync(var1x);
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(
                                                () -> Component.literal("§a[Экономика] Выдано " + var2x + " монет игроку " + var1x.getGameProfile().getName()),
                                                true
                                             );
                                          var1x.sendSystemMessage(Component.literal("§a[Экономика] Вам начислено " + var2x + " монет!"));
                                       }

                                       return 1;
                                    }
                                 )
                           )
                     )
               )
         );
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("givedollars").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  Commands.argument("player", EntityArgument.player())
                     .then(
                        Commands.argument("amount", IntegerArgumentType.integer(1))
                           .executes(
                              var0x -> {
                                 ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                 int var2x = IntegerArgumentType.getInteger(var0x, "amount");
                                 FLPVUserDataManager.UserData var3x = FLPVUserDataManager.getUserData(var1x.getUUID(), var1x.getGameProfile().getName());
                                 if (var3x != null) {
                                    FLPVBank.note(var1x.getGameProfile().getName(), "Выдача администратором");
                                    var3x.dollars += var2x;
                                    FLPVUserDataManager.saveUserData(var1x.getUUID(), var3x);
                                    FLPVUserDataManager.triggerSync(var1x);
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(() -> Component.literal("§a[Экономика] Выдано " + var2x + " $ игроку " + var1x.getGameProfile().getName()), true);
                                    var1x.sendSystemMessage(Component.literal("§a[Экономика] Вам начислено " + var2x + " $!"));
                                 }

                                 return 1;
                              }
                           )
                     )
               )
         );
      var0.getDispatcher()
         .register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("tps").requires(var0x -> var0x.hasPermission(2))).executes(var0x -> {
            MinecraftServer var1x = ((CommandSourceStack)var0x.getSource()).getServer();
            long[] var2x = var1x.tickTimes;
            long var3x = 0L;

            for (long var8 : var2x) {
               var3x += var8;
            }

            double var10 = (double)var3x / var2x.length * 1.0E-6;
            double var11 = var10 > 0.0 ? Math.min(20.0, 1000.0 / var10) : 20.0;
            String var9 = String.format("§6Server TPS: §a%.2f§r (average MSPT: §e%.2f ms§r)", var11, var10);
            ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var9), false);
            return 1;
         }));
      var0.getDispatcher()
         .register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mspt").requires(var0x -> var0x.hasPermission(2))).executes(var0x -> {
            MinecraftServer var1x = ((CommandSourceStack)var0x.getSource()).getServer();
            long[] var2x = var1x.tickTimes;
            long var3x = 0L;

            for (long var8 : var2x) {
               var3x += var8;
            }

            double var10 = (double)var3x / var2x.length * 1.0E-6;
            double var11 = var10 > 0.0 ? Math.min(20.0, 1000.0 / var10) : 20.0;
            String var9 = String.format("§6Server MSPT: §e%.2f ms§r (TPS: §a%.2f§r)", var10, var11);
            ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var9), false);
            return 1;
         }));
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2));
      var1.then(Commands.literal("reload").executes(var0x -> {
         boolean var1x = FLPVServerData.reload(((CommandSourceStack)var0x.getSource()).getServer());
         FLPVServerPoints.loadFromConfig();
         FLPVServerSupplyPoints.loadFromConfig();
         FLPVBases.loadFromConfig();
         if (var1x) {
            ServerNetworkHelper.sendMapToAll(((CommandSourceStack)var0x.getSource()).getServer());
         }

         ServerNetworkHelper.sendPointsToAll(((CommandSourceStack)var0x.getSource()).getServer());
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new BasesSyncPacket(FLPVBases.all()));
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("FLPV reloaded and synchronized."), true);
         return 1;
      }));
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("auth")
               .then(Commands.literal("reset").then(Commands.argument("username", StringArgumentType.word()).executes(var0x -> {
                  String var1x = StringArgumentType.getString(var0x, "username");
                  boolean var2x = FLPVAuthStorage.resetPassword(var1x);
                  if (var2x) {
                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(() -> Component.literal("§aПароль для пользователя " + var1x + " успешно сброшен!"), true);
                  } else {
                     ((CommandSourceStack)var0x.getSource())
                        .sendFailure(Component.literal("§cПользователь " + var1x + " не найден в базе auth_credentials.json"));
                  }

                  return var2x ? 1 : 0;
               }))))
            .then(
               Commands.literal("set")
                  .then(
                     Commands.argument("username", StringArgumentType.word())
                        .then(Commands.argument("password", StringArgumentType.string()).executes(var0x -> {
                           String var1x = StringArgumentType.getString(var0x, "username");
                           String var2x = StringArgumentType.getString(var0x, "password");
                           FLPVAuthStorage.setPassword(var1x, var2x);
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(() -> Component.literal("§aНовый пароль для " + var1x + " успешно установлен!"), true);
                           return 1;
                        }))
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("coin")
               .then(
                  Commands.literal("give")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.argument("amount", IntegerArgumentType.integer(0))
                                 .executes(
                                    var0x -> {
                                       ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                       int var2x = IntegerArgumentType.getInteger(var0x, "amount");
                                       FLPVUserDataManager.UserData var3x = FLPVUserDataManager.getUserData(var1x.getUUID(), var1x.getGameProfile().getName());
                                       var3x.coins += var2x;
                                       FLPVUserDataManager.saveUserData(var1x.getGameProfile().getName(), var3x);
                                       FLPVUserDataManager.triggerSync(var1x);
                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(
                                             () -> Component.literal("Gave " + var2x + " coins to " + var1x.getGameProfile().getName() + ". Total: " + var3x.coins),
                                             true
                                          );
                                       return 1;
                                    }
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("ungive")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("amount", IntegerArgumentType.integer(0))
                              .executes(
                                 var0x -> {
                                    ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                    int var2x = IntegerArgumentType.getInteger(var0x, "amount");
                                    FLPVUserDataManager.UserData var3x = FLPVUserDataManager.getUserData(var1x.getUUID(), var1x.getGameProfile().getName());
                                    var3x.coins = Math.max(0, var3x.coins - var2x);
                                    FLPVUserDataManager.saveUserData(var1x.getGameProfile().getName(), var3x);
                                    FLPVUserDataManager.triggerSync(var1x);
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal("Ungave " + var2x + " coins from " + var1x.getGameProfile().getName() + ". Total: " + var3x.coins),
                                          true
                                       );
                                    return 1;
                                 }
                              )
                        )
                  )
            )
      );
      var1.then(Commands.literal("inventory").then(Commands.literal("clear").then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
         ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
         FLPVUserDataManager.UserData var2x = FLPVUserDataManager.getUserData(var1x.getUUID(), var1x.getGameProfile().getName());
         var2x.inventory.clear();
         var2x.equippedItems.clear();
         var2x.equippedKnife = "";
         var2x.equippedPatch = "";
         FLPVUserDataManager.saveUserData(var1x.getGameProfile().getName(), var2x);
         FLPVUserDataManager.triggerSync(var1x);
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("Cleared cosmetic inventory of " + var1x.getGameProfile().getName()), true);
         return 1;
      }))));
      var1.then(
         Commands.literal("protection")
            .then(
               ((LiteralArgumentBuilder)Commands.literal("height")
                     .then(
                        Commands.argument("y", IntegerArgumentType.integer(-64, 320))
                           .executes(
                              var0x -> {
                                 int var1x = IntegerArgumentType.getInteger(var0x, "y");
                                 setProtectionHeight(var1x);
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§6[FLPV] §aВерхняя граница защищённого слоя установлена: Y="
                                             + var1x
                                             + " (блоки от "
                                             + var1x
                                             + " до 0 и ниже защищены)"
                                       ),
                                       true
                                    );
                                 return 1;
                              }
                           )
                     ))
                  .executes(
                     var0x -> {
                        int var1x = getProtectionHeight();
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(() -> Component.literal("§6[FLPV] §eТекущая верхняя граница защищённого слоя: Y=" + var1x), false);
                        return 1;
                     }
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("map")
                        .then(Commands.literal("status").executes(var0x -> mapStatusCommand((CommandSourceStack)var0x.getSource()))))
                     .then(Commands.literal("cancel").executes(var0x -> mapCancelCommand((CommandSourceStack)var0x.getSource()))))
                  .then(Commands.literal("reshare").executes(var0x -> mapReshareCommand((CommandSourceStack)var0x.getSource()))))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("point1").executes(var0x -> setMapPoint((CommandSourceStack)var0x.getSource(), true, null, null)))
                     .then(
                        Commands.argument("x", DoubleArgumentType.doubleArg())
                           .then(
                              Commands.argument("z", DoubleArgumentType.doubleArg())
                                 .executes(
                                    var0x -> setMapPoint(
                                       (CommandSourceStack)var0x.getSource(),
                                       true,
                                       DoubleArgumentType.getDouble(var0x, "x"),
                                       DoubleArgumentType.getDouble(var0x, "z")
                                    )
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("point2").executes(var0x -> setMapPoint((CommandSourceStack)var0x.getSource(), false, null, null)))
                  .then(
                     Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(
                           Commands.argument("z", DoubleArgumentType.doubleArg())
                              .executes(
                                 var0x -> setMapPoint(
                                    (CommandSourceStack)var0x.getSource(),
                                    false,
                                    DoubleArgumentType.getDouble(var0x, "x"),
                                    DoubleArgumentType.getDouble(var0x, "z")
                                 )
                              )
                        )
                  )
            )
            .then(
               ((LiteralArgumentBuilder)Commands.literal("pos1").executes(var0x -> setMapPoint((CommandSourceStack)var0x.getSource(), true, null, null)))
                  .then(
                     Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(
                           Commands.argument("z", DoubleArgumentType.doubleArg())
                              .executes(
                                 var0x -> setMapPoint(
                                    (CommandSourceStack)var0x.getSource(),
                                    true,
                                    DoubleArgumentType.getDouble(var0x, "x"),
                                    DoubleArgumentType.getDouble(var0x, "z")
                                 )
                              )
                        )
                  )
            )
            .then(
               ((LiteralArgumentBuilder)Commands.literal("pos2").executes(var0x -> setMapPoint((CommandSourceStack)var0x.getSource(), false, null, null)))
                  .then(
                     Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(
                           Commands.argument("z", DoubleArgumentType.doubleArg())
                              .executes(
                                 var0x -> setMapPoint(
                                    (CommandSourceStack)var0x.getSource(),
                                    false,
                                    DoubleArgumentType.getDouble(var0x, "x"),
                                    DoubleArgumentType.getDouble(var0x, "z")
                                 )
                              )
                        )
                  )
            )
            .then(
               ((LiteralArgumentBuilder)Commands.literal("render")
                     .executes(var0x -> renderMapCommand((CommandSourceStack)var0x.getSource(), 64, false, false)))
                  .then(
                     Commands.argument("rowsPerTick", IntegerArgumentType.integer(1, 512))
                        .executes(
                           var0x -> renderMapCommand((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "rowsPerTick"), false, false)
                        )
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("bounds")
               .then(
                  Commands.literal("a")
                     .then(
                        Commands.argument("x", DoubleArgumentType.doubleArg()).then(Commands.argument("z", DoubleArgumentType.doubleArg()).executes(var0x -> {
                           double var1x = DoubleArgumentType.getDouble(var0x, "x");
                           double var3x = DoubleArgumentType.getDouble(var0x, "z");
                           FLPVConfig.MAP_MIN_X.set(var1x);
                           FLPVConfig.MAP_MIN_Z.set(var3x);
                           FLPVConfig.SPEC.save();
                           FLPVServerData.reload(((CommandSourceStack)var0x.getSource()).getServer());
                           ServerNetworkHelper.sendMapToAll(((CommandSourceStack)var0x.getSource()).getServer());
                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("FLPV corner A set to " + var1x + ", " + var3x), true);
                           return 1;
                        }))
                     )
               ))
            .then(
               Commands.literal("b")
                  .then(Commands.argument("x", DoubleArgumentType.doubleArg()).then(Commands.argument("z", DoubleArgumentType.doubleArg()).executes(var0x -> {
                     double var1x = DoubleArgumentType.getDouble(var0x, "x");
                     double var3x = DoubleArgumentType.getDouble(var0x, "z");
                     FLPVConfig.MAP_MAX_X.set(var1x);
                     FLPVConfig.MAP_MAX_Z.set(var3x);
                     FLPVConfig.SPEC.save();
                     FLPVServerData.reload(((CommandSourceStack)var0x.getSource()).getServer());
                     ServerNetworkHelper.sendMapToAll(((CommandSourceStack)var0x.getSource()).getServer());
                     ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("FLPV corner B set to " + var1x + ", " + var3x), true);
                     return 1;
                  })))
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("pointsnab")
               .then(
                  Commands.argument("letter", StringArgumentType.word())
                     .executes(var0x -> setSupplyPointHere((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "letter"), 12.0, ""))
                     .then(
                        Commands.argument("radius", DoubleArgumentType.doubleArg(0.1))
                           .executes(
                              var0x -> setSupplyPointHere(
                                 (CommandSourceStack)var0x.getSource(),
                                 StringArgumentType.getString(var0x, "letter"),
                                 DoubleArgumentType.getDouble(var0x, "radius"),
                                 ""
                              )
                           )
                           .then(
                              Commands.argument("name", StringArgumentType.greedyString())
                                 .executes(
                                    var0x -> setSupplyPointHere(
                                       (CommandSourceStack)var0x.getSource(),
                                       StringArgumentType.getString(var0x, "letter"),
                                       DoubleArgumentType.getDouble(var0x, "radius"),
                                       StringArgumentType.getString(var0x, "name")
                                    )
                                 )
                           )
                     )
                     .then(
                        Commands.argument("x", DoubleArgumentType.doubleArg())
                           .then(
                              Commands.argument("z", DoubleArgumentType.doubleArg())
                                 .executes(
                                    var0x -> setSupplyPoint(
                                       (CommandSourceStack)var0x.getSource(),
                                       StringArgumentType.getString(var0x, "letter"),
                                       DoubleArgumentType.getDouble(var0x, "x"),
                                       DoubleArgumentType.getDouble(var0x, "z"),
                                       12.0,
                                       ""
                                    )
                                 )
                                 .then(
                                    Commands.argument("radius", DoubleArgumentType.doubleArg(0.1))
                                       .executes(
                                          var0x -> setSupplyPoint(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "letter"),
                                             DoubleArgumentType.getDouble(var0x, "x"),
                                             DoubleArgumentType.getDouble(var0x, "z"),
                                             DoubleArgumentType.getDouble(var0x, "radius"),
                                             ""
                                          )
                                       )
                                       .then(
                                          Commands.argument("name", StringArgumentType.greedyString())
                                             .executes(
                                                var0x -> setSupplyPoint(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   StringArgumentType.getString(var0x, "letter"),
                                                   DoubleArgumentType.getDouble(var0x, "x"),
                                                   DoubleArgumentType.getDouble(var0x, "z"),
                                                   DoubleArgumentType.getDouble(var0x, "radius"),
                                                   StringArgumentType.getString(var0x, "name")
                                                )
                                             )
                                       )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("letter", StringArgumentType.word())
                        .executes(var0x -> removeSupplyPoint((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "letter")))
                  )
            )
            .then(Commands.literal("clear").executes(var0x -> {
               FLPVServerSupplyPoints.clear();
               ServerNetworkHelper.sendSupplyPointsToAll(((CommandSourceStack)var0x.getSource()).getServer());
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("FLPV supply points cleared."), true);
               return 1;
            }))
            .then(
               Commands.literal("list")
                  .executes(
                     var0x -> {
                        List<SupplyPoint> var1x = FLPVServerSupplyPoints.all();
                        if (var1x.isEmpty()) {
                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("FLPV: no supply points."), false);
                        } else {
                           StringBuilder var2x = new StringBuilder("FLPV Supply points:");

                           for (SupplyPoint var4 : var1x) {
                              var2x.append('\n')
                                 .append(var4.letter())
                                 .append(" -> ")
                                 .append(var4.x())
                                 .append(", ")
                                 .append(var4.z())
                                 .append(" [")
                                 .append(var4.supply())
                                 .append("/")
                                 .append(var4.maxSupply())
                                 .append(" MS]");
                           }

                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var2x.toString()), false);
                        }

                        return var1x.size();
                     }
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("point")
               .then(
                  Commands.literal("set")
                     .then(
                        Commands.argument("letter", StringArgumentType.word())
                           .executes(var0x -> setPointHere((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "letter"), 6.0, ""))
                           .then(
                              Commands.argument("radius", DoubleArgumentType.doubleArg(0.1))
                                 .executes(
                                    var0x -> setPointHere(
                                       (CommandSourceStack)var0x.getSource(),
                                       StringArgumentType.getString(var0x, "letter"),
                                       DoubleArgumentType.getDouble(var0x, "radius"),
                                       ""
                                    )
                                 )
                                 .then(
                                    Commands.argument("name", StringArgumentType.greedyString())
                                       .executes(
                                          var0x -> setPointHere(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "letter"),
                                             DoubleArgumentType.getDouble(var0x, "radius"),
                                             StringArgumentType.getString(var0x, "name")
                                          )
                                       )
                                 )
                           )
                           .then(
                              Commands.argument("x", DoubleArgumentType.doubleArg())
                                 .then(
                                    Commands.argument("z", DoubleArgumentType.doubleArg())
                                       .executes(
                                          var0x -> setPoint(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "letter"),
                                             DoubleArgumentType.getDouble(var0x, "x"),
                                             DoubleArgumentType.getDouble(var0x, "z"),
                                             6.0,
                                             ""
                                          )
                                       )
                                       .then(
                                          Commands.argument("radius", DoubleArgumentType.doubleArg(0.1))
                                             .executes(
                                                var0x -> setPoint(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   StringArgumentType.getString(var0x, "letter"),
                                                   DoubleArgumentType.getDouble(var0x, "x"),
                                                   DoubleArgumentType.getDouble(var0x, "z"),
                                                   DoubleArgumentType.getDouble(var0x, "radius"),
                                                   ""
                                                )
                                             )
                                             .then(
                                                Commands.argument("name", StringArgumentType.greedyString())
                                                   .executes(
                                                      var0x -> setPoint(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         StringArgumentType.getString(var0x, "letter"),
                                                         DoubleArgumentType.getDouble(var0x, "x"),
                                                         DoubleArgumentType.getDouble(var0x, "z"),
                                                         DoubleArgumentType.getDouble(var0x, "radius"),
                                                         StringArgumentType.getString(var0x, "name")
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("letter", StringArgumentType.word())
                        .suggests(LETTER_SUGGESTIONS)
                        .executes(var0x -> removePoint((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "letter")))
                  )
            )
            .then(
               Commands.literal("capture")
                  .then(
                     Commands.argument("letter", StringArgumentType.word())
                        .suggests(LETTER_SUGGESTIONS)
                        .then(
                           Commands.argument("owner", StringArgumentType.word())
                              .suggests(POINT_OWNER_SUGGESTIONS)
                              .executes(
                                 var0x -> capturePoint(
                                    (CommandSourceStack)var0x.getSource(),
                                    StringArgumentType.getString(var0x, "letter"),
                                    StringArgumentType.getString(var0x, "owner")
                                 )
                              )
                        )
                  )
            )
            .then(Commands.literal("clear").executes(var0x -> {
               FLPVServerPoints.clear();
               ServerNetworkHelper.sendPointsToAll(((CommandSourceStack)var0x.getSource()).getServer());
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("FLPV points cleared."), true);
               return 1;
            }))
            .then(
               Commands.literal("list")
                  .executes(
                     var0x -> {
                        List<CapturePoint> var1x = FLPVServerPoints.all();
                        if (var1x.isEmpty()) {
                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("FLPV: no points."), false);
                        } else {
                           StringBuilder var2x = new StringBuilder("FLPV points:");

                           for (CapturePoint var4 : var1x) {
                              var2x.append('\n')
                                 .append(var4.letter())
                                 .append(" -> ")
                                 .append(var4.x())
                                 .append(", ")
                                 .append(var4.z())
                                 .append(" [")
                                 .append(var4.owner().configName())
                                 .append(']');
                           }

                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var2x.toString()), false);
                        }

                        return var1x.size();
                     }
                  )
            )
      );
      var1.then(
         Commands.literal("spawn")
            .then(
               Commands.literal("set")
                  .then(
                     Commands.argument("letter", StringArgumentType.word())
                        .suggests(LETTER_SUGGESTIONS)
                        .then(
                           Commands.argument("team", StringArgumentType.word())
                              .suggests(BASE_TEAM_SUGGESTIONS)
                              .executes(
                                 var0x -> setPointSpawnCommand(
                                    (CommandSourceStack)var0x.getSource(),
                                    StringArgumentType.getString(var0x, "letter"),
                                    StringArgumentType.getString(var0x, "team")
                                 )
                              )
                              .then(
                                 Commands.argument("x", DoubleArgumentType.doubleArg())
                                    .then(
                                       Commands.argument("y", DoubleArgumentType.doubleArg())
                                          .then(
                                             Commands.argument("z", DoubleArgumentType.doubleArg())
                                                .executes(
                                                   var0x -> setPointSpawnCoordsCommand(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      StringArgumentType.getString(var0x, "letter"),
                                                      StringArgumentType.getString(var0x, "team"),
                                                      DoubleArgumentType.getDouble(var0x, "x"),
                                                      DoubleArgumentType.getDouble(var0x, "y"),
                                                      DoubleArgumentType.getDouble(var0x, "z")
                                                   )
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      ((LiteralArgumentBuilder)var1.then(
            Commands.literal("baseborder")
               .then(
                  Commands.argument("team", StringArgumentType.word())
                     .then(
                        Commands.argument("slot", StringArgumentType.word())
                           .executes(
                              var0x -> setBaseCorner(
                                 (CommandSourceStack)var0x.getSource(),
                                 StringArgumentType.getString(var0x, "team"),
                                 StringArgumentType.getString(var0x, "slot")
                              )
                           )
                     )
               )
         ))
         .then(
            ((LiteralArgumentBuilder)Commands.literal("base")
                  .then(
                     Commands.literal("set")
                        .then(
                           Commands.argument("team", StringArgumentType.word())
                              .suggests(BASE_TEAM_SUGGESTIONS)
                              .then(
                                 Commands.argument("slot", StringArgumentType.word())
                                    .suggests(BASE_SLOT_SUGGESTIONS)
                                    .executes(
                                       var0x -> setBaseCorner(
                                          (CommandSourceStack)var0x.getSource(),
                                          StringArgumentType.getString(var0x, "team"),
                                          StringArgumentType.getString(var0x, "slot")
                                       )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("spawn")
                     .then(
                        Commands.literal("set")
                           .then(
                              Commands.argument("team", StringArgumentType.word())
                                 .suggests(BASE_TEAM_SUGGESTIONS)
                                 .executes(var0x -> setBaseSpawnCommand((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "team")))
                                 .then(
                                    Commands.argument("x", DoubleArgumentType.doubleArg())
                                       .then(
                                          Commands.argument("y", DoubleArgumentType.doubleArg())
                                             .then(
                                                Commands.argument("z", DoubleArgumentType.doubleArg())
                                                   .executes(
                                                      var0x -> setBaseSpawnCoordsCommand(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         StringArgumentType.getString(var0x, "team"),
                                                         DoubleArgumentType.getDouble(var0x, "x"),
                                                         DoubleArgumentType.getDouble(var0x, "y"),
                                                         DoubleArgumentType.getDouble(var0x, "z")
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               )
         );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("team")
               .then(
                  Commands.literal("set")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.argument("team", StringArgumentType.word())
                                 .suggests(TEAM_SUGGESTIONS)
                                 .executes(
                                    var0x -> setPlayerTeam(
                                       (CommandSourceStack)var0x.getSource(),
                                       EntityArgument.getPlayer(var0x, "player"),
                                       StringArgumentType.getString(var0x, "team")
                                    )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("clear")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(var0x -> setPlayerTeam((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player"), "none"))
                  )
            )
            .then(Commands.literal("reset").executes(var0x -> {
               FLPVTeams.resetMatch();
               FLPVTabList.resetTeams(((CommandSourceStack)var0x.getSource()).getServer());
               FLPVSquads.resetMatch();
               FLPVStats.reset();
               RESPAWN_COOLDOWN_ENDS.clear();
               PERSISTENT_TRACKED_VEHICLES.clear();
               SERVER_VEHICLE_TEAM_MAP.clear();
               SERVER_VEHICLE_FACTION_MAP.clear();
               updateGameState(FLPVServerEvents.GameState.NONE);
               timerEndMillis = 0L;
               FLPVServerData.resetScores();
               captureProgress.clear();
               capturingTeamMap.clear();
               scoreAccumulatorSeconds = 0;
               ServerNetworkHelper.sendTeamsToAll(((CommandSourceStack)var0x.getSource()).getServer());
               ServerNetworkHelper.sendUniformsToAll(((CommandSourceStack)var0x.getSource()).getServer());
               ServerNetworkHelper.sendSquadsToAll(((CommandSourceStack)var0x.getSource()).getServer());
               ServerNetworkHelper.sendScoresToAll(((CommandSourceStack)var0x.getSource()).getServer());
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("FLPV teams and scores reset for current match."), true);
               return 1;
            }))
            .then(
               Commands.literal("get")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(var0x -> getPlayerTeam((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("markers").then(Commands.literal("clear").executes(var0x -> {
               FLPVMarkers.clear();
               FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new MarkersSyncPacket(List.of(), List.of()));
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("All FLPV markers cleared."), true);
               return 1;
            }))).then(Commands.literal("clear_player").then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
               ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
               String var2x = var1x.getGameProfile().getName();
               FLPVMarkers.removeElementsOf(var2x, ((CommandSourceStack)var0x.getSource()).getServer());
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§aAll markers and lines of " + var2x + " cleared."), true);
               return 1;
            }))))
            .then(
               Commands.literal("ban")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           var0x -> {
                              ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                              String var2x = var1x.getGameProfile().getName();
                              FLPVMarkers.banPlayer(var2x);
                              FLPVMarkers.removeElementsOf(var2x, ((CommandSourceStack)var0x.getSource()).getServer());
                              FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1x), new MarkersSyncPacket(List.of(), List.of()));
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal("§cPlayer " + var2x + " has been banned from placing markers. Existing markers cleared."), true
                                 );
                              var1x.sendSystemMessage(Component.literal("§cВы были забанены админом. Вы больше не можете ставить маркеры."));
                              return 1;
                           }
                        )
                  )
            )
            .then(Commands.literal("unban").then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
               ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
               String var2x = var1x.getGameProfile().getName();
               FLPVMarkers.unbanPlayer(var2x);
               ((CommandSourceStack)var0x.getSource())
                  .sendSuccess(() -> Component.literal("§aPlayer " + var2x + " has been unbanned from placing markers."), true);
               var1x.sendSystemMessage(Component.literal("§aВы были разбанены. Вы снова можете ставить маркеры."));
               return 1;
            })))
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("rank")
               .then(
                  Commands.literal("set")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.argument("rank", StringArgumentType.greedyString())
                                 .suggests((var0x, var1x) -> {
                                    for (FLPVRanks.Rank var5 : FLPVRanks.Rank.values()) {
                                       var1x.suggest(var5.getDisplayName());
                                    }

                                    return var1x.buildFuture();
                                 })
                                 .executes(
                                    var0x -> {
                                       ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                       String var2x = StringArgumentType.getString(var0x, "rank");
                                       FLPVRanks.Rank var3x = FLPVRanks.Rank.parse(var2x);
                                       if (var3x == null) {
                                          StringBuilder var4 = new StringBuilder();

                                          for (FLPVRanks.Rank var8 : FLPVRanks.Rank.values()) {
                                             if (var4.length() > 0) {
                                                var4.append(", ");
                                             }

                                             var4.append(var8.level()).append(" ").append(var8.getDisplayName());
                                          }

                                          ((CommandSourceStack)var0x.getSource())
                                             .sendFailure(Component.literal("Нет такого звания: «" + var2x + "». Звания: " + var4));
                                          return 0;
                                       } else {
                                          FLPVLevels.setRank(var1x.getUUID(), var3x);
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(
                                                () -> Component.literal(
                                                   "§a[FLPV] Игроку §e"
                                                      + var1x.getGameProfile().getName()
                                                      + " §aустановлено звание: §6"
                                                      + var3x.getDisplayName()
                                                      + " §7["
                                                      + var3x.getShortTag()
                                                      + "]"
                                                ),
                                                true
                                             );
                                          var1x.sendSystemMessage(
                                             Component.literal(
                                                "§6[FLPV] Вам присвоено звание: §a" + var3x.getDisplayName() + " §7[" + var3x.getShortTag() + "]"
                                             )
                                          );
                                          return 1;
                                       }
                                    }
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("get")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           var0x -> {
                              ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                              FLPVRanks.Rank var2x = FLPVLevels.getRank(var1x.getUUID());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§a[FLPV] Игрок §e"
                                          + var1x.getGameProfile().getName()
                                          + " §aимеет звание: §6"
                                          + var2x.getDisplayName()
                                          + " §7["
                                          + var2x.getShortTag()
                                          + "] (ур. "
                                          + var2x.level()
                                          + ")"
                                    ),
                                    false
                                 );
                              return 1;
                           }
                        )
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("unit")
               .then(
                  Commands.literal("set")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.argument("unit", StringArgumentType.string())
                                 .executes(
                                    var0x -> {
                                       ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                       String var2x = StringArgumentType.getString(var0x, "unit");
                                       FLPVRanks.Subdivision var3x = FLPVRanks.Subdivision.byName(var2x);
                                       if (var3x == FLPVRanks.Subdivision.NONE) {
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendFailure(Component.literal("§c[FLPV] Неизвестное подразделение: " + var2x + " §7(ШБ, РБ, ЛБ, ВС, ТБ, ВП)"));
                                          return 0;
                                       } else {
                                          FLPVUnits.setUnit(var1x.getUUID(), var3x);
                                          ServerNetworkHelper.sendUnitsToAll(((CommandSourceStack)var0x.getSource()).getServer());
                                          var1x.refreshTabListName();
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(
                                                () -> Component.literal(
                                                   "§a[FLPV] Игрок §e"
                                                      + var1x.getGameProfile().getName()
                                                      + " §aзачислен в подразделение: §6"
                                                      + var3x.getFullName()
                                                      + " §7["
                                                      + var3x.getTag()
                                                      + "]"
                                                ),
                                                true
                                             );
                                          var1x.sendSystemMessage(
                                             Component.literal(
                                                "§6[FLPV] Вы зачислены в подразделение: §a" + var3x.getFullName() + " §7[" + var3x.getTag() + "]"
                                             )
                                          );
                                          return 1;
                                       }
                                    }
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("get")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           var0x -> {
                              ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                              FLPVRanks.Subdivision var2x = FLPVUnits.getUnit(var1x.getUUID());
                              boolean var3x = FLPVUnits.isCommander(var1x.getUUID());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§a[FLPV] Игрок §e"
                                          + var1x.getGameProfile().getName()
                                          + " §aподразделение: §6"
                                          + var2x.getFullName()
                                          + " §7["
                                          + var2x.getTag()
                                          + "]"
                                          + (var3x ? " §b(командир)" : "")
                                    ),
                                    false
                                 );
                              return 1;
                           }
                        )
                  )
            )
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           var0x -> {
                              ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                              FLPVUnits.removeUnit(var1x.getUUID());
                              ServerNetworkHelper.sendUnitsToAll(((CommandSourceStack)var0x.getSource()).getServer());
                              var1x.refreshTabListName();
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(() -> Component.literal("§a[FLPV] Игрок §e" + var1x.getGameProfile().getName() + " §aснят с подразделения."), true);
                              var1x.sendSystemMessage(Component.literal("§6[FLPV] Вы сняты с подразделения."));
                              return 1;
                           }
                        )
                  )
            )
            .then(
               Commands.literal("list")
                  .executes(
                     var0x -> {
                        Map<UUID, FLPVRanks.Subdivision> var1x = FLPVUnits.getAllUnits();
                        MinecraftServer var2x = ((CommandSourceStack)var0x.getSource()).getServer();
                        EnumMap<FLPVRanks.Subdivision, List<String>> var3x = new EnumMap<>(FLPVRanks.Subdivision.class);

                        for (Entry var5 : var1x.entrySet()) {
                           if (var5.getValue() != FLPVRanks.Subdivision.NONE) {
                              String var6 = var2x.getProfileCache() != null
                                 ? var2x.getProfileCache().get((UUID)var5.getKey()).map(var0xx -> var0xx.getName()).orElse(((UUID)var5.getKey()).toString())
                                 : ((UUID)var5.getKey()).toString();
                              boolean var7 = FLPVUnits.isCommander((UUID)var5.getKey());
                              var3x.computeIfAbsent((FLPVRanks.Subdivision)var5.getValue(), var0xx -> new ArrayList<>()).add(var7 ? "§b" + var6 + "★§7" : var6);
                           }
                        }

                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6=== Подразделения ==="), false);

                        for (FLPVRanks.Subdivision var12 : FLPVRanks.Subdivision.values()) {
                           if (var12 != FLPVRanks.Subdivision.NONE) {
                              List var8 = var3x.getOrDefault(var12, Collections.emptyList());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§e" + var12.getTag() + " §7(" + var12.getFullName() + "): §f" + (var8.isEmpty() ? "—" : String.join(", ", var8))
                                    ),
                                    false
                                 );
                           }
                        }

                        return 1;
                     }
                  )
            )
            .then(
               Commands.literal("commander")
                  .then(
                     Commands.argument("unit", StringArgumentType.string())
                        .then(
                           Commands.literal("clear")
                              .executes(
                                 var0x -> {
                                    String var1x = StringArgumentType.getString(var0x, "unit");
                                    FLPVRanks.Subdivision var2x = FLPVRanks.Subdivision.byName(var1x);
                                    FLPVUnits.clearCommander(FLPVTeam.BLUE, var2x);
                                    FLPVUnits.clearCommander(FLPVTeam.RED, var2x);
                                    ServerNetworkHelper.sendUnitsToAll(((CommandSourceStack)var0x.getSource()).getServer());
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(() -> Component.literal("§a[FLPV] Командир подразделения §6" + var2x.getTag() + " §aснят."), true);
                                    return 1;
                                 }
                              )
                        )
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .executes(
                                 var0x -> {
                                    ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                    String var2x = StringArgumentType.getString(var0x, "unit");
                                    FLPVRanks.Subdivision var3x = FLPVRanks.Subdivision.byName(var2x);
                                    FLPVTeam var4 = FLPVTeams.teamOf(var1x);
                                    FLPVRanks.Rank var5 = FLPVLevels.getRank(var1x.getUUID());
                                    FLPVUnits.CommanderResult var6 = FLPVUnits.setCommander(var4, var3x, var1x.getUUID(), var5, false);
                                    switch (var6) {
                                       case OK:
                                          ServerNetworkHelper.sendUnitsToAll(((CommandSourceStack)var0x.getSource()).getServer());
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(
                                                () -> Component.literal(
                                                   "§a[FLPV] §e"
                                                      + var1x.getGameProfile().getName()
                                                      + " §aназначен командиром §6"
                                                      + var3x.getTag()
                                                      + " §7("
                                                      + var4.label()
                                                      + ")"
                                                ),
                                                true
                                             );
                                          var1x.sendSystemMessage(Component.literal("§6[FLPV] Вы назначены командиром подразделения §a" + var3x.getFullName()));
                                          return 1;
                                       case NO_UNIT:
                                          ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[FLPV] Неизвестное подразделение: " + var2x));
                                          return 0;
                                       case BAD_FACTION:
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendFailure(Component.literal("§c[FLPV] У игрока не назначена боевая фракция (НАТО/Россия)."));
                                          return 0;
                                       case LOW_RANK:
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendFailure(
                                                Component.literal(
                                                   "§c[FLPV] Звание игрока ниже требуемого для командира (нужно не ниже: "
                                                      + FLPVUnits.MIN_COMMANDER_RANK.getDisplayName()
                                                      + ")."
                                                )
                                             );
                                          return 0;
                                       case NOT_IN_UNIT:
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendFailure(
                                                Component.literal(
                                                   "§c[FLPV] Игрок не состоит в подразделении "
                                                      + var3x.getTag()
                                                      + ". Сначала: /fp unit set "
                                                      + var1x.getGameProfile().getName()
                                                      + " "
                                                      + var3x.getTag()
                                                )
                                             );
                                          return 0;
                                       case ALREADY_TAKEN:
                                       default:
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendFailure(
                                                Component.literal(
                                                   "§c[FLPV] У подразделения "
                                                      + var3x.getTag()
                                                      + " уже есть командир. Снимите: /fp unit commander "
                                                      + var3x.getTag()
                                                      + " clear"
                                                )
                                             );
                                          return 0;
                                    }
                                 }
                              )
                        )
                  )
            )
      );
      FLPVRoleCommands.attach(var1);
      FLPVAreas.attach(var1);
      FLPVSpawnZone.attach(var1);
      FLPVExplosions.attach(var1);
      FLPVCrateZone.attach(var1);
      FLPVLoaderJob.attach(var1);
      FLPVTrucker.attach(var1);
      CrateYard.attach(var1);
      FLPVLumber.attach(var1);
      FLPVEconomyWipe.attach(var1);
      FLPVPriceBook.attach(var1);
      FLPVRefillCrates.attach(var1);
      FLPVSkladChests.attach(var1);
      FLPVCapture.attach(var1);
      FLPVMapRollback.attach(var1);
      FLPVBridges.attach(var1);
      FLPVSideBalance.attach(var1);
      FLPVHangar.attach(var1);
      FLPVResearchCommands.attach(var1);
      FLPVClientCheck.attach(var1);
      FLPVKpz.attach(var1);
      FLPVPvp.attach(var1);
      FLPVOrgCommands.attach(var1);
      FLPVHeads.attach(var1);
      FLPVNetStat.attach(var1);
      FLPVDiag.attach(var1);
      FLPVGarageCommands.attach(var1);
      FLPVAdminTags.attach(var1);
      FLPVCommandGuard.attach(var1);
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("base")
               .then(
                  Commands.literal("create")
                     .then(
                        Commands.argument("id", StringArgumentType.word())
                           .executes(
                              var0x -> {
                                 String var1x = StringArgumentType.getString(var0x, "id");
                                 if (FLPVBaseRegistry.exists(var1x)) {
                                    ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[FLPV] База '" + var1x + "' уже существует."));
                                    return 0;
                                 } else {
                                    FLPVBaseRegistry.create(var1x, var1x);
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal("§a[FLPV] База §e" + var1x + " §aсоздана. Установите спавн: /fp base setspawn " + var1x),
                                          true
                                       );
                                    return 1;
                                 }
                              }
                           )
                           .then(
                              Commands.argument("name", StringArgumentType.greedyString())
                                 .executes(
                                    var0x -> {
                                       String var1x = StringArgumentType.getString(var0x, "id");
                                       String var2x = StringArgumentType.getString(var0x, "name");
                                       if (FLPVBaseRegistry.exists(var1x)) {
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendFailure(Component.literal("§c[FLPV] База '" + var1x + "' уже существует."));
                                          return 0;
                                       } else {
                                          FLPVBaseRegistry.create(var1x, var2x);
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(
                                                () -> Component.literal(
                                                   "§a[FLPV] База §e" + var1x + " §7(" + var2x + ") §aсоздана. Спавн: /fp base setspawn " + var1x
                                                ),
                                                true
                                             );
                                          return 1;
                                       }
                                    }
                                 )
                           )
                     )
               ))
            .then(Commands.literal("delete").then(Commands.argument("id", StringArgumentType.word()).executes(var0x -> {
               String var1x = StringArgumentType.getString(var0x, "id");
               boolean var2x = FLPVBaseRegistry.delete(var1x);
               if (var2x) {
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[FLPV] База §e" + var1x + " §aудалена."), true);
                  return 1;
               } else {
                  ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[FLPV] База '" + var1x + "' не найдена."));
                  return 0;
               }
            })))
            .then(
               Commands.literal("setspawn")
                  .then(
                     Commands.argument("id", StringArgumentType.word())
                        .executes(
                           var0x -> {
                              CommandSourceStack var1x = (CommandSourceStack)var0x.getSource();
                              if (!var1x.isPlayer()) {
                                 var1x.sendFailure(Component.literal("§c[FLPV] Команду setspawn должен выполнять игрок (позиция берётся из вашего положения)."));
                                 return 0;
                              } else {
                                 String var2x = StringArgumentType.getString(var0x, "id");
                                 if (!FLPVBaseRegistry.exists(var2x)) {
                                    var1x.sendFailure(Component.literal("§c[FLPV] База '" + var2x + "' не найдена."));
                                    return 0;
                                 } else {
                                    ServerPlayer var3x = var1x.getPlayer();
                                    String var4 = var3x.level().dimension().location().toString();
                                    FLPVBaseRegistry.setSpawn(var2x, var4, var3x.getX(), var3x.getY(), var3x.getZ());
                                    var1x.sendSuccess(
                                       () -> Component.literal(
                                          "§a[FLPV] Спавн базы §e"
                                             + var2x
                                             + " §aустановлен: §7"
                                             + (int)var3x.getX()
                                             + ", "
                                             + (int)var3x.getY()
                                             + ", "
                                             + (int)var3x.getZ()
                                       ),
                                       true
                                    );
                                    return 1;
                                 }
                              }
                           }
                        )
                  )
            )
            .then(Commands.literal("info").then(Commands.argument("id", StringArgumentType.word()).executes(var0x -> {
               String var1x = StringArgumentType.getString(var0x, "id");
               FLPVBaseRegistry.Base var2x = FLPVBaseRegistry.get(var1x);
               CommandSourceStack var3x = (CommandSourceStack)var0x.getSource();
               if (var2x == null) {
                  var3x.sendFailure(Component.literal("§c[FLPV] База '" + var1x + "' не найдена."));
                  return 0;
               } else {
                  String var4 = var2x.hasSpawn ? var2x.dimension + " " + (int)var2x.spawnX + "," + (int)var2x.spawnY + "," + (int)var2x.spawnZ : "не задан";
                  var3x.sendSuccess(() -> Component.literal("§6[FLPV] База §e" + var2x.id + " §7(" + var2x.name + ")§6: спавн §f" + var4), false);
                  return 1;
               }
            })))
            .then(Commands.literal("list").executes(var0x -> {
               List<FLPVBaseRegistry.Base> var1x = FLPVBaseRegistry.all();
               CommandSourceStack var2x = (CommandSourceStack)var0x.getSource();
               var2x.sendSuccess(() -> Component.literal("§6=== Базы (" + var1x.size() + ") ==="), false);

               for (FLPVBaseRegistry.Base var4 : var1x) {
                  var2x.sendSuccess(() -> Component.literal("§e" + var4.id + " §7(" + var4.name + ") " + (var4.hasSpawn ? "§aспавн ✓" : "§cбез спавна")), false);
               }

               return 1;
            }))
            .then(
               Commands.literal("set")
                  .then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("base", StringArgumentType.word()).executes(var0x -> {
                     ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                     String var2x = StringArgumentType.getString(var0x, "base");
                     boolean var3x = FLPVBaseRegistry.assign(var1x.getUUID(), var2x);
                     CommandSourceStack var4 = (CommandSourceStack)var0x.getSource();
                     if (!var3x) {
                        var4.sendFailure(Component.literal("§c[FLPV] База '" + var2x + "' не найдена. Список: /fp base list"));
                        return 0;
                     } else {
                        var4.sendSuccess(() -> Component.literal("§a[FLPV] Игроку §e" + var1x.getGameProfile().getName() + " §aназначена база: §6" + var2x), true);
                        var1x.sendSystemMessage(Component.literal("§6[FLPV] Вам назначена база: §a" + var2x));
                        return 1;
                     }
                  })))
            )
            .then(
               Commands.literal("unset")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           var0x -> {
                              ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                              FLPVBaseRegistry.unassign(var1x.getUUID());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(() -> Component.literal("§a[FLPV] У игрока §e" + var1x.getGameProfile().getName() + " §aснято назначение базы."), true);
                              return 1;
                           }
                        )
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("zone")
               .then(
                  Commands.literal("create")
                     .then(
                        Commands.argument("id", StringArgumentType.word())
                           .then(
                              Commands.argument("type", StringArgumentType.word())
                                 .then(
                                    Commands.argument("pos1", BlockPosArgument.blockPos())
                                       .then(
                                          Commands.argument("pos2", BlockPosArgument.blockPos())
                                             .executes(
                                                var0x -> {
                                                   String var1x = StringArgumentType.getString(var0x, "id");
                                                   ZoneType var2x = ZoneType.byName(StringArgumentType.getString(var0x, "type"));
                                                   BlockPos var3x = BlockPosArgument.getLoadedBlockPos(var0x, "pos1");
                                                   BlockPos var4 = BlockPosArgument.getLoadedBlockPos(var0x, "pos2");
                                                   String var5 = ((CommandSourceStack)var0x.getSource()).getLevel().dimension().location().toString();
                                                   if (FLPVZones.exists(var1x)) {
                                                      ((CommandSourceStack)var0x.getSource())
                                                         .sendFailure(Component.literal("§c[FLPV] Зона '" + var1x + "' уже существует."));
                                                      return 0;
                                                   } else {
                                                      FLPVZones.create(
                                                         var1x,
                                                         var2x,
                                                         var5,
                                                         var3x.getX(),
                                                         var3x.getY(),
                                                         var3x.getZ(),
                                                         var4.getX() + 1,
                                                         var4.getY() + 1,
                                                         var4.getZ() + 1,
                                                         var1x
                                                      );
                                                      ((CommandSourceStack)var0x.getSource())
                                                         .sendSuccess(
                                                            () -> Component.literal("§a[FLPV] Зона §e" + var1x + " §a(" + var2x.label() + ") создана."), true
                                                         );
                                                      return 1;
                                                   }
                                                }
                                             )
                                       )
                                 )
                           )
                     )
               ))
            .then(Commands.literal("delete").then(Commands.argument("id", StringArgumentType.word()).executes(var0x -> {
               String var1x = StringArgumentType.getString(var0x, "id");
               boolean var2x = FLPVZones.delete(var1x);
               if (var2x) {
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[FLPV] Зона §e" + var1x + " §aудалена."), true);
                  return 1;
               } else {
                  ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[FLPV] Зона '" + var1x + "' не найдена."));
                  return 0;
               }
            })))
            .then(
               Commands.literal("list")
                  .executes(
                     var0x -> {
                        List<Zone> var1x = FLPVZones.all();
                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6=== Зоны (" + var1x.size() + ") ==="), false);

                        for (Zone var3x : var1x) {
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(
                                 () -> Component.literal(
                                    "§e"
                                       + var3x.id
                                       + " §7["
                                       + var3x.type.label()
                                       + "] §f"
                                       + var3x.dimension
                                       + " §7("
                                       + (int)var3x.minX
                                       + ","
                                       + (int)var3x.minY
                                       + ","
                                       + (int)var3x.minZ
                                       + ")-("
                                       + (int)var3x.maxX
                                       + ","
                                       + (int)var3x.maxY
                                       + ","
                                       + (int)var3x.maxZ
                                       + ")"
                                 ),
                                 false
                              );
                        }

                        return 1;
                     }
                  )
            )
            .then(
               Commands.literal("info")
                  .then(
                     Commands.argument("id", StringArgumentType.word())
                        .executes(
                           var0x -> {
                              String var1x = StringArgumentType.getString(var0x, "id");
                              Zone var2x = FLPVZones.get(var1x);
                              if (var2x == null) {
                                 ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[FLPV] Зона '" + var1x + "' не найдена."));
                                 return 0;
                              } else {
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§6[FLPV] Зона §e"
                                             + var2x.id
                                             + "§6: тип §f"
                                             + var2x.type.label()
                                             + "§6, измерение §f"
                                             + var2x.dimension
                                             + "§6, углы §f("
                                             + (int)var2x.minX
                                             + ","
                                             + (int)var2x.minY
                                             + ","
                                             + (int)var2x.minZ
                                             + ")-("
                                             + (int)var2x.maxX
                                             + ","
                                             + (int)var2x.maxY
                                             + ","
                                             + (int)var2x.maxZ
                                             + ")"
                                       ),
                                       false
                                    );
                                 return 1;
                              }
                           }
                        )
                  )
            )
      );
      var1.then(
         Commands.literal("faction")
            .then(
               Commands.literal("set")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("team", StringArgumentType.word())
                              .suggests(TEAM_SUGGESTIONS)
                              .executes(
                                 var0x -> {
                                    ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                    String var2x = StringArgumentType.getString(var0x, "team");
                                    FLPVTeam var3x = FLPVTeam.parse(var2x);
                                    FLPVTeams.setTeam(var1x, var3x);
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal(
                                             "§a[FLPV] Игроку §e" + var1x.getGameProfile().getName() + " §aустановлена фракция: §6" + var3x.label()
                                          ),
                                          true
                                       );
                                    var1x.sendSystemMessage(Component.literal("§6[FLPV] Ваша сторона изменена на: §a" + var3x.label()));
                                    return 1;
                                 }
                              )
                        )
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("respawn").executes(var0x -> {
               if (!((CommandSourceStack)var0x.getSource()).isPlayer()) {
                  ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Specify player when running from console."));
                  return 0;
               } else {
                  return respawnPlayerCommand((CommandSourceStack)var0x.getSource(), ((CommandSourceStack)var0x.getSource()).getPlayer());
               }
            }))
            .then(
               Commands.argument("player", EntityArgument.player())
                  .executes(var0x -> respawnPlayerCommand((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
            )
      );
      var1.then(
         Commands.literal("copy_chest")
            .executes(
               var0x -> {
                  if (!((CommandSourceStack)var0x.getSource()).isPlayer()) {
                     ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Эту команду может использовать только игрок."));
                     return 0;
                  } else {
                     ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayer();
                     if (var1x == null) {
                        return 0;
                     } else {
                        double var2x = 8.0;
                        HitResult var4 = var1x.pick(var2x, 1.0F, false);
                        if (var4.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && var4 instanceof BlockHitResult var5) {
                           BlockPos var6 = var5.getBlockPos();
                           if (var1x.serverLevel().getBlockEntity(var6) instanceof Container var8) {
                              StringBuilder var9 = new StringBuilder();
                              boolean var10 = true;

                              for (int var11 = 0; var11 < var8.getContainerSize(); var11++) {
                                 ItemStack var12 = var8.getItem(var11);
                                 if (!var12.isEmpty()) {
                                    var10 = false;
                                    String var13 = ForgeRegistries.ITEMS.getKey(var12.getItem()).toString();
                                    int var14 = var12.getCount();
                                    var9.append("{slot: ").append(var11).append(", id: \"").append(var13).append("\"").append(", count: ").append(var14);
                                    if (var12.hasTag()) {
                                       var9.append(", nbt: '").append(var12.getTag().toString()).append("'");
                                    }

                                    var9.append("}\n");
                                 }
                              }

                              if (var10) {
                                 ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Сундук пуст."));
                                 return 0;
                              } else {
                                 String var15 = var9.toString();
                                 MutableComponent var16 = Component.literal("§a[СКОПИРОВАТЬ СОДЕРЖИМОЕ СУНДУКА]")
                                    .withStyle(
                                       var1xx -> var1xx.withClickEvent(new ClickEvent(Action.COPY_TO_CLIPBOARD, var15))
                                          .withHoverEvent(
                                             new HoverEvent(
                                                net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                                Component.literal("Нажмите, чтобы скопировать все предметы и их NBT в буфер обмена")
                                             )
                                          )
                                    );
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(() -> Component.literal("§2Содержимое сундука готово: ").append(var16), false);
                                 return 1;
                              }
                           } else {
                              ((CommandSourceStack)var0x.getSource())
                                 .sendFailure(Component.literal("Блок, на который вы смотрите, не является контейнером (сундуком)."));
                              return 0;
                           }
                        } else {
                           ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Вы должны смотреть на сундук (максимум 8 блоков)."));
                           return 0;
                        }
                     }
                  }
               }
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("level")
                     .then(
                        Commands.literal("add")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .then(
                                    Commands.argument("amount", IntegerArgumentType.integer(1))
                                       .executes(
                                          var0x -> {
                                             ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                             int var2x = IntegerArgumentType.getInteger(var0x, "amount");
                                             FLPVLevels.addLevel(var1x.getUUID(), var2x);
                                             ((CommandSourceStack)var0x.getSource())
                                                .sendSuccess(
                                                   () -> Component.literal("Добавлено " + var2x + " опыта игроку " + var1x.getGameProfile().getName()), true
                                                );
                                             return 1;
                                          }
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("remove")
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .then(
                                 Commands.argument("amount", IntegerArgumentType.integer(1))
                                    .executes(
                                       var0x -> {
                                          ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                          int var2x = IntegerArgumentType.getInteger(var0x, "amount");
                                          FLPVLevels.addLevel(var1x.getUUID(), -var2x);
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(() -> Component.literal("Убрано " + var2x + " опыта у игрока " + var1x.getGameProfile().getName()), true);
                                          return 1;
                                       }
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("set")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.argument("value", IntegerArgumentType.integer(0))
                                 .executes(
                                    var0x -> {
                                       ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                       int var2x = IntegerArgumentType.getInteger(var0x, "value");
                                       FLPVLevels.setLevel(var1x.getUUID(), var2x);
                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(() -> Component.literal("Установлено " + var2x + " опыта игроку " + var1x.getGameProfile().getName()), true);
                                       return 1;
                                    }
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("get")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           var0x -> {
                              ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                              int var2x = FLPVLevels.getLevel(var1x.getUUID());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "Опыт игрока "
                                          + var1x.getGameProfile().getName()
                                          + ": "
                                          + var2x
                                          + " (Звание: "
                                          + FLPVLevels.getRankNameForIndex(FLPVLevels.getRankIndex(var2x))
                                          + ")"
                                    ),
                                    false
                                 );
                              return 1;
                           }
                        )
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "tent"
                              )
                              .executes(var0x -> spawnTentCommand((CommandSourceStack)var0x.getSource())))
                           .then(Commands.literal("createtest").executes(var0x -> createTentTest((CommandSourceStack)var0x.getSource()))))
                        .then(Commands.literal("tentpos").executes(var0x -> setTentTestPos((CommandSourceStack)var0x.getSource()))))
                     .then(Commands.literal("create").executes(var0x -> createTentTemplate((CommandSourceStack)var0x.getSource()))))
                  .then(Commands.literal("spawn").executes(var0x -> spawnTentCommand((CommandSourceStack)var0x.getSource()))))
               .then(
                  Commands.literal("remove")
                     .executes(
                        var0x -> FLPVBuild.removeNearestStructure(
                           commandPlayer((CommandSourceStack)var0x.getSource()), FLPVStructures.MAIN_TENT_STRUCTURE, 15.0
                        )
                     )
               ))
            .then(Commands.literal("cancel").executes(var0x -> cancelTentTest((CommandSourceStack)var0x.getSource())))
      );
      var1.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("maintenance")
                     .then(Commands.literal("red").executes(var0x -> spawnMaintenanceCommand((CommandSourceStack)var0x.getSource(), FLPVTeam.RED))))
                  .then(Commands.literal("blue").executes(var0x -> spawnMaintenanceCommand((CommandSourceStack)var0x.getSource(), FLPVTeam.BLUE))))
               .then(Commands.literal("remove").executes(var0x -> FLPVBuild.removeMaintenanceNearest(commandPlayer((CommandSourceStack)var0x.getSource())))))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("vehicle")
                        .then(
                           Commands.literal("add")
                              .then(
                                 Commands.argument("side", StringArgumentType.word())
                                    .then(
                                       Commands.argument("supplies", IntegerArgumentType.integer(0))
                                          .then(
                                             Commands.argument("rank", StringArgumentType.word())
                                                .then(
                                                   Commands.argument("cooldown", IntegerArgumentType.integer(0))
                                                      .executes(
                                                         var0x -> addVehicleMaintenanceCommand(
                                                            (CommandSourceStack)var0x.getSource(),
                                                            StringArgumentType.getString(var0x, "side"),
                                                            IntegerArgumentType.getInteger(var0x, "supplies"),
                                                            StringArgumentType.getString(var0x, "rank"),
                                                            IntegerArgumentType.getInteger(var0x, "cooldown")
                                                         )
                                                      )
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("remove")
                           .then(
                              Commands.argument("side", StringArgumentType.word())
                                 .then(
                                    Commands.argument("id", IntegerArgumentType.integer(1))
                                       .executes(
                                          var0x -> removeVehicleMaintenanceCommand(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "side"),
                                             IntegerArgumentType.getInteger(var0x, "id")
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("list")
                        .then(
                           Commands.argument("side", StringArgumentType.word())
                              .executes(
                                 var0x -> listVehiclesMaintenanceCommand((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"))
                              )
                        )
                  )
            )
      );
      var1.then(Commands.literal("remove").executes(var0x -> FLPVBuild.removeLookedAtStructure(commandPlayer((CommandSourceStack)var0x.getSource()))));
      var1.then(Commands.literal("delete").executes(var0x -> FLPVBuild.removeLookedAtStructure(commandPlayer((CommandSourceStack)var0x.getSource()))));
      var1.then(
         Commands.literal("build")
            .then(
               Commands.argument("structure", StringArgumentType.word())
                  .executes(var0x -> buildStructure((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "structure")))
            )
      );
      var1.then(Commands.literal("debug").then(Commands.literal("hitboxes").then(Commands.argument("enabled", BoolArgumentType.bool()).executes(var0x -> {
         CommandSourceStack var1x = (CommandSourceStack)var0x.getSource();
         ServerPlayer var2x = var1x.getPlayerOrException();
         boolean var3x = BoolArgumentType.getBool(var0x, "enabled");
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2x), new FLPVDebugHitboxesPacket(var3x));
         var1x.sendSuccess(() -> Component.literal("Коллизии построек: " + (var3x ? "включены" : "отключены")), false);
         return 1;
      }))));
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("promotion")
               .then(
                  Commands.literal("status")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .executes(
                              var0x -> {
                                 ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                 PromotionData.PromotionView var2x = FLPVPromotion.buildView(var1x);
                                 CommandSourceStack var3x = (CommandSourceStack)var0x.getSource();
                                 var3x.sendSuccess(() -> Component.literal("§6=== Повышение: §e" + var2x.playerName() + " §6==="), false);
                                 var3x.sendSuccess(
                                    () -> Component.literal(
                                       "§7Сторона: §f"
                                          + var2x.factionLabel()
                                          + " §7| Звание: §f"
                                          + var2x.rankName()
                                          + " ["
                                          + var2x.rankTag()
                                          + "] §7| Подразделение: §f"
                                          + var2x.unitTag()
                                    ),
                                    false
                                 );
                                 if (var2x.maxRank()) {
                                    var3x.sendSuccess(() -> Component.literal("§aМаксимальное звание."), false);
                                 } else {
                                    var3x.sendSuccess(
                                       () -> Component.literal("§7Следующее: §f" + var2x.nextRankName() + " [" + var2x.nextRankTag() + "]"), false
                                    );

                                    for (PromotionData.TaskView var5 : var2x.tasks()) {
                                       String var6 = var5.complete() ? "§a✓" : "§7○";
                                       var3x.sendSuccess(
                                          () -> Component.literal(var6 + " §f" + var5.title() + " §7(" + var5.current() + "/" + var5.required() + ")"), false
                                       );
                                    }

                                    var3x.sendSuccess(
                                       () -> Component.literal(var2x.readyForPromotion() ? "§a§lГОТОВ К ПОВЫШЕНИЮ" : "§eНе все задания выполнены"), false
                                    );
                                 }

                                 return 1;
                              }
                           )
                     )
               ))
            .then(
               Commands.literal("clear")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           var0x -> {
                              ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                              FLPVPromotion.clear(var1x.getUUID());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal("§a[FLPV] Прогресс повышения игрока §e" + var1x.getGameProfile().getName() + " §aсброшен."), true
                                 );
                              return 1;
                           }
                        )
                  )
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("kpp")
               .then(
                  Commands.literal("create")
                     .then(
                        Commands.argument("name", StringArgumentType.word())
                           .then(
                              Commands.argument("radius", IntegerArgumentType.integer(2, 200))
                                 .executes(
                                    var0x -> {
                                       ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                                       String var2x = StringArgumentType.getString(var0x, "name");
                                       int var3x = IntegerArgumentType.getInteger(var0x, "radius");
                                       double var4 = var1x.getX();
                                       double var6 = var1x.getY();
                                       double var8 = var1x.getZ();
                                       String var10 = var1x.level().dimension().location().toString();
                                       FLPVZones.create(
                                          var2x,
                                          ZoneType.CHECKPOINT,
                                          var10,
                                          var4 - var3x,
                                          var6 - 5.0,
                                          var8 - var3x,
                                          var4 + var3x,
                                          var6 + 10.0,
                                          var8 + var3x,
                                          var2x
                                       );
                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(
                                             () -> Component.literal(
                                                "§a[FLPV] Зона КПП §e" + var2x + " §a(радиус " + var3x + " блоков) успешно создана на ваших координатах!"
                                             ),
                                             true
                                          );
                                       return 1;
                                    }
                                 )
                           )
                     )
               ))
            .then(Commands.literal("remove").then(Commands.argument("name", StringArgumentType.word()).executes(var0x -> {
               String var1x = StringArgumentType.getString(var0x, "name");
               boolean var2x = FLPVZones.delete(var1x);
               if (var2x) {
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[FLPV] Зона КПП §e" + var1x + " §aудалена!"), true);
               } else {
                  ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[FLPV] Зона с именем " + var1x + " не найдена."));
               }

               return var2x ? 1 : 0;
            })))
            .then(
               Commands.literal("list")
                  .executes(
                     var0x -> {
                        List<Zone> var1x = FLPVZones.all();
                        if (var1x.isEmpty()) {
                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§e[FLPV] Нет активных зон КПП."), false);
                           return 0;
                        } else {
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(() -> Component.literal("§a=== Активные зоны КПП (" + var1x.size() + ") ==="), false);

                           for (Zone var3x : var1x) {
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§7- §e"
                                          + var3x.name
                                          + " §7("
                                          + var3x.type
                                          + ") ["
                                          + (int)var3x.minX
                                          + ", "
                                          + (int)var3x.minY
                                          + ", "
                                          + (int)var3x.minZ
                                          + " -> "
                                          + (int)var3x.maxX
                                          + ", "
                                          + (int)var3x.maxY
                                          + ", "
                                          + (int)var3x.maxZ
                                          + "]"
                                    ),
                                    false
                                 );
                           }

                           return var1x.size();
                        }
                     }
                  )
            )
      );
      ArgumentBuilder var2 = ((LiteralArgumentBuilder)Commands.literal("dummy")
            .then(
               ((LiteralArgumentBuilder)Commands.literal("spawn")
                     .executes(var0x -> FLPVDummyManager.spawnDummy((CommandSourceStack)var0x.getSource(), "Test_Player", "red")))
                  .then(
                     Commands.argument("name", StringArgumentType.word())
                        .executes(
                           var0x -> FLPVDummyManager.spawnDummy((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), "red")
                        )
                        .then(
                           Commands.argument("team", StringArgumentType.word())
                              .suggests(TEAM_SUGGESTIONS)
                              .executes(
                                 var0x -> FLPVDummyManager.spawnDummy(
                                    (CommandSourceStack)var0x.getSource(),
                                    StringArgumentType.getString(var0x, "name"),
                                    StringArgumentType.getString(var0x, "team")
                                 )
                              )
                        )
                  )
            ))
         .then(
            Commands.literal("get")
               .then(
                  Commands.argument("type", StringArgumentType.word())
                     .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(new String[]{"pass", "othet", "tryd", "traid"}, var1x))
                     .executes(
                        var0x -> FLPVDummyManager.handleDummyGetOffer((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "type"))
                     )
               )
         )
         .then(
            ((LiteralArgumentBuilder)Commands.literal("tp").executes(var0x -> FLPVDummyManager.teleportToDummy((CommandSourceStack)var0x.getSource(), "")))
               .then(
                  Commands.argument("target", StringArgumentType.word())
                     .executes(var0x -> FLPVDummyManager.teleportToDummy((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "target")))
               )
         )
         .then(
            ((LiteralArgumentBuilder)Commands.literal("verb")
                  .executes(var0x -> FLPVDummyManager.spawnRecruiter((CommandSourceStack)var0x.getSource(), "Штабной_Вербовщик", "none")))
               .then(
                  Commands.argument("name", StringArgumentType.word())
                     .executes(
                        var0x -> FLPVDummyManager.spawnRecruiter((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), "none")
                     )
               )
         )
         .then(FLPVEconomyCommands.npcNode("helper"))
         .then(
            ((LiteralArgumentBuilder)Commands.literal("remove").executes(var0x -> FLPVDummyManager.removeDummy((CommandSourceStack)var0x.getSource(), "")))
               .then(
                  Commands.argument("target", StringArgumentType.word())
                     .executes(var0x -> FLPVDummyManager.removeDummy((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "target")))
               )
         )
         .then(Commands.literal("list").executes(var0x -> FLPVDummyManager.listDummies((CommandSourceStack)var0x.getSource())));
      LiteralArgumentBuilder var3 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dummyverb")
            .executes(var0x -> FLPVDummyManager.spawnRecruiter((CommandSourceStack)var0x.getSource(), "Штабной_Вербовщик", "none")))
         .then(
            Commands.argument("name", StringArgumentType.word())
               .executes(var0x -> FLPVDummyManager.spawnRecruiter((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), "none"))
         );
      var1.then(var2);
      var1.then(var3);
      var0.getDispatcher().register(var1);
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dummyverb").requires(var0x -> var0x.hasPermission(2)))
                  .executes(var0x -> FLPVDummyManager.spawnRecruiter((CommandSourceStack)var0x.getSource(), "Штабной_Вербовщик", "none")))
               .then(
                  Commands.argument("name", StringArgumentType.word())
                     .executes(
                        var0x -> FLPVDummyManager.spawnRecruiter((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), "none")
                     )
               )
         );
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("podpis")
               .then(
                  Commands.argument("player", EntityArgument.player())
                     .then(
                        Commands.argument("task", StringArgumentType.string())
                           .executes(
                              var0x -> {
                                 if (!((CommandSourceStack)var0x.getSource()).isPlayer()) {
                                    ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Только игрок может подписывать."));
                                    return 0;
                                 } else {
                                    ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayer();
                                    ServerPlayer var2x = EntityArgument.getPlayer(var0x, "player");
                                    String var3x = StringArgumentType.getString(var0x, "task");
                                    FLPVPromotion.SignResult var4 = FLPVPromotion.sign(var1x, var2x, var3x);
                                    CommandSourceStack var5 = (CommandSourceStack)var0x.getSource();
                                    switch (var4) {
                                       case OK:
                                          var5.sendSuccess(
                                             () -> Component.literal(
                                                "§a[Повышение] Вы подписали задание '" + var3x + "' игроку §e" + var2x.getGameProfile().getName()
                                             ),
                                             false
                                          );
                                          var2x.sendSystemMessage(
                                             Component.literal("§a[Повышение] §e" + var1x.getGameProfile().getName() + " §aподписал ваше задание: §f" + var3x)
                                          );
                                          return 1;
                                       case SELF_SIGN:
                                          var5.sendFailure(Component.literal("§cНельзя подписывать самому себе."));
                                          return 0;
                                       case NO_TASK:
                                          var5.sendFailure(Component.literal("§cУ игрока нет такого задания на текущем повышении."));
                                          return 0;
                                       case WRONG_TYPE:
                                          var5.sendFailure(Component.literal("§cЭто задание не подписывается."));
                                          return 0;
                                       case ALREADY_COMPLETE:
                                          var5.sendFailure(Component.literal("§eЗадание уже собрало нужные подписи."));
                                          return 0;
                                       case LOW_RANK:
                                          var5.sendFailure(Component.literal("§cВаше звание недостаточно для подписи этого задания."));
                                          return 0;
                                       case ALREADY_SIGNED:
                                          var5.sendFailure(Component.literal("§eВы уже подписывали это задание."));
                                          return 0;
                                       case COOLDOWN:
                                          var5.sendFailure(
                                             Component.literal(
                                                "§eЭтому бойцу уже ставили штамп недавно: следующий через "
                                                   + FLPVPromotion.stampWaitSeconds(var2x.getUUID())
                                                   + " с (не чаще раза в 3 минуты)."
                                             )
                                          );
                                          return 0;
                                       case FACTION_MISMATCH:
                                       default:
                                          var5.sendFailure(Component.literal("§cПодписывать может только игрок вашей стороны."));
                                          return 0;
                                    }
                                 }
                              }
                           )
                     )
               )
         );
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("otchet").executes(var0x -> {
         if (!((CommandSourceStack)var0x.getSource()).isPlayer()) {
            return 0;
         } else {
            ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayer();
            PromotionData.PromotionView var2x = FLPVPromotion.buildView(var1x);
            ServerNetworkHelper.openReportBook(var1x, var2x);
            FLPVRecruitPath.onOwnDocument(var1x, 2);
            return 1;
         }
      })).then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
         if (!((CommandSourceStack)var0x.getSource()).isPlayer()) {
            return 0;
         } else {
            ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayer();
            ServerPlayer var2x = EntityArgument.getPlayer(var0x, "player");
            if (var1x.hasPermissions(2) || FLPVTeams.teamOf(var1x).isPlayable() && FLPVFriendlyFire.sameFaction(var1x, var2x)) {
               PromotionData.PromotionView var3x = FLPVPromotion.buildView(var2x);
               ServerNetworkHelper.openReportBook(var1x, var3x);
               return 1;
            } else {
               ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§cОтчётную книгу можно открыть только бойцу своей стороны."));
               return 0;
            }
         }
      })));
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("reportbook").executes(var0x -> {
         if (!((CommandSourceStack)var0x.getSource()).isPlayer()) {
            return 0;
         } else {
            ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayer();
            PromotionData.PromotionView var2x = FLPVPromotion.buildView(var1x);
            ServerNetworkHelper.openReportBook(var1x, var2x);
            FLPVRecruitPath.onOwnDocument(var1x, 2);
            return 1;
         }
      })).then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
         if (!((CommandSourceStack)var0x.getSource()).isPlayer()) {
            return 0;
         } else {
            ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayer();
            ServerPlayer var2x = EntityArgument.getPlayer(var0x, "player");
            if (var1x.hasPermissions(2) || FLPVTeams.teamOf(var1x).isPlayable() && FLPVFriendlyFire.sameFaction(var1x, var2x)) {
               PromotionData.PromotionView var3x = FLPVPromotion.buildView(var2x);
               ServerNetworkHelper.openReportBook(var1x, var3x);
               return 1;
            } else {
               ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§cОтчётную книгу можно открыть только бойцу своей стороны."));
               return 0;
            }
         }
      })));
      FLPVRain.register(var0.getDispatcher());
      FLPVUgonkaCommands.register(var0.getDispatcher());
      FLPVInvsee.register(var0.getDispatcher());
      FLPVFpCommands.register(var0.getDispatcher());
   }

   private static int createTentTest(CommandSourceStack var0) {
      ServerPlayer var1 = commandPlayer(var0);
      if (var1 == null) {
         return 0;
      } else {
         BlockPos var2 = tentTargetPos(var1);
         return sendTentResult(var0, FLPVBuild.beginTentTest(var1, var2, var1.getDirection().getOpposite()));
      }
   }

   private static int setTentTestPos(CommandSourceStack var0) {
      ServerPlayer var1 = commandPlayer(var0);
      return var1 == null ? 0 : sendTentResult(var0, FLPVBuild.setTentTestTablePos(var1, tentTargetPos(var1)));
   }

   private static int createTentTemplate(CommandSourceStack var0) {
      ServerPlayer var1 = commandPlayer(var0);
      return var1 == null ? 0 : sendTentResult(var0, FLPVBuild.finishTentTemplate(var1));
   }

   private static int cancelTentTest(CommandSourceStack var0) {
      ServerPlayer var1 = commandPlayer(var0);
      if (var1 == null) {
         return 0;
      } else {
         FLPVBuild.cancelTentTest(var1);
         var0.sendSuccess(() -> Component.literal("Тест палатки отменён."), false);
         return 1;
      }
   }

   private static int spawnTentCommand(CommandSourceStack var0) {
      ServerPlayer var1 = commandPlayer(var0);
      if (var1 == null) {
         return 0;
      } else {
         BlockPos var2 = tentTargetPos(var1);
         FLPVServerEvents.TentZone var3 = tentZoneAt(var2.getX() + 0.5, var2.getZ() + 0.5);
         if (var3 == null) {
            var3 = nearestTentZone(var2.getX() + 0.5, var2.getZ() + 0.5);
         }

         String var4 = var3 == null ? "" : var3.locationKey();
         String var5 = var3 == null ? "вне известных зон" : var3.name();
         FLPV.LOGGER
            .info(
               "Executing /fp tent spawn for {} anchor={} facing={} zone={}", new Object[]{var1.getGameProfile().getName(), var2, var1.getDirection().getOpposite(), var4}
            );
         FLPVBuild.TentCommandResult var6 = FLPVBuild.spawnTent(var1, var2, var1.getDirection().getOpposite(), var4);
         if (var6.success()) {
            var0.sendSuccess(() -> Component.literal(var6.message() + " Зона: " + var5 + "."), true);
            return 1;
         } else {
            FLPV.LOGGER.warn("/fp tent spawn failed for {} at {}: {}", new Object[]{var1.getGameProfile().getName(), var2, var6.message()});
            var0.sendFailure(Component.literal(var6.message()));
            return 0;
         }
      }
   }

   private static int spawnMaintenanceCommand(CommandSourceStack var0, FLPVTeam var1) {
      ServerPlayer var2 = commandPlayer(var0);
      if (var2 == null) {
         return 0;
      } else {
         BlockPos var3 = tentTargetPos(var2);
         Direction var4 = var2.getDirection().getOpposite();

         float var5 = switch (var4) {
            case EAST -> 90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
         };
         FLPVBuild.PlacementResult var6 = FLPVBuild.placePermanent(
            var2, FLPVStructures.MAINTENANCE, var3.getX() + 0.5, var3.getY(), var3.getZ() + 0.5, var5, var1
         );
         if (var6.success()) {
            var0.sendSuccess(() -> Component.literal(var6.message() + " Пункт техобслуживания успешно установлен для стороны " + var1.name() + "."), true);
            return 1;
         } else {
            var0.sendFailure(Component.literal(var6.message()));
            return 0;
         }
      }
   }

   private static ServerPlayer commandPlayer(CommandSourceStack var0) {
      try {
         return var0.getPlayerOrException();
      } catch (Exception var2) {
         var0.sendFailure(Component.literal("Команда доступна только игроку."));
         return null;
      }
   }

   private static int sendTentResult(CommandSourceStack var0, FLPVBuild.TentCommandResult var1) {
      if (var1.success()) {
         var0.sendSuccess(() -> Component.literal(var1.message()), false);
         return 1;
      } else {
         var0.sendFailure(Component.literal(var1.message()));
         return 0;
      }
   }

   private static BlockPos tentTargetPos(ServerPlayer var0) {
      return var0.pick(40.0, 1.0F, false) instanceof BlockHitResult var2 ? var2.getBlockPos().relative(var2.getDirection()) : var0.blockPosition();
   }

   private static FLPVServerEvents.TentZone tentZoneAt(double var0, double var2) {
      for (MapBase var5 : FLPVBases.all()) {
         if (var0 >= var5.minX() && var0 <= var5.maxX() && var2 >= var5.minZ() && var2 <= var5.maxZ()) {
            return new FLPVServerEvents.TentZone("BASE_" + (var5.team() == MapBase.Team.RED ? "RED" : "BLUE"), "База");
         }
      }

      for (CapturePoint var12 : FLPVServerPoints.all()) {
         double var6 = var0 - var12.x();
         double var8 = var2 - var12.z();
         if (var6 * var6 + var8 * var8 <= var12.radius() * var12.radius()) {
            char var10 = Character.toUpperCase(var12.letter());
            return new FLPVServerEvents.TentZone("P_" + var10, "Точка " + var10);
         }
      }

      return null;
   }

   private static FLPVServerEvents.TentZone nearestTentZone(double var0, double var2) {
      FLPVServerEvents.TentZone var4 = null;
      double var5 = Double.POSITIVE_INFINITY;

      for (MapBase var8 : FLPVBases.all()) {
         double var9 = var0 - var8.centerX();
         double var11 = var2 - var8.centerZ();
         double var13 = var9 * var9 + var11 * var11;
         if (var13 < var5) {
            var5 = var13;
            var4 = new FLPVServerEvents.TentZone("BASE_" + (var8.team() == MapBase.Team.RED ? "RED" : "BLUE"), "База");
         }
      }

      for (CapturePoint var17 : FLPVServerPoints.all()) {
         double var18 = var0 - var17.x();
         double var19 = var2 - var17.z();
         double var20 = var18 * var18 + var19 * var19;
         if (var20 < var5) {
            char var15 = Character.toUpperCase(var17.letter());
            var5 = var20;
            var4 = new FLPVServerEvents.TentZone("P_" + var15, "Точка " + var15);
         }
      }

      return var4;
   }

   private static int buildStructure(CommandSourceStack var0, String var1) {
      ServerPlayer var2;
      try {
         var2 = var0.getPlayerOrException();
      } catch (Exception var13) {
         var0.sendFailure(Component.literal("Run this command as a player."));
         return 0;
      }

      FLPVStructures var3;
      try {
         var3 = FLPVStructures.valueOf(var1.toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException var12) {
         var0.sendFailure(
            Component.literal(
               "Неизвестная структура. Доступно: RADIO, AMMO, MAINTENANCE, HELIPAD, SANDBAGS_LOW, SANDBAGS_WALL, SAND_BLOCKS, (Главная палатка: /fp tent)."
            )
         );
         return 0;
      }

      if (!var3.appearsInBuildMenu()) {
         var0.sendFailure(Component.literal("Эта структура ставится через команду /fp tent."));
         return 0;
      } else {
         FLPVTeam var4 = FLPVTeams.teamOf(var2);
         if (!var4.isPlayable()) {
            var0.sendFailure(Component.literal("Вы не в игре."));
            return 0;
         } else {
            HitResult var5 = var2.pick(20.0, 1.0F, false);
            double var6;
            double var8;
            if (var5.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
               BlockHitResult var10 = (BlockHitResult)var5;
               BlockPos var11 = var10.getBlockPos();
               var6 = var11.getX() + 0.5;
               var8 = var11.getZ() + 0.5;
            } else {
               var6 = var2.getX();
               var8 = var2.getZ();
            }

            FLPVBuild.ZoneCheck var14 = FLPVBuild.checkZone(var4, var6, var8);
            if (!var14.allowed()) {
               var0.sendFailure(Component.literal(var14.reason()));
               return 0;
            } else {
               boolean var15 = FLPVBuild.purchase(var2, var14.locationKey(), var3);
               return var15 ? 1 : 0;
            }
         }
      }
   }

   private static int setSupplyPointHere(CommandSourceStack var0, String var1, double var2, String var4) {
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("Specify coordinates when running from console."));
         return 0;
      } else {
         ServerPlayer var5 = var0.getPlayer();
         if (var5 == null) {
            var0.sendFailure(Component.literal("No player context."));
            return 0;
         } else {
            return setSupplyPoint(var0, var1, var5.getX(), var5.getZ(), var2, var4);
         }
      }
   }

   private static int setSupplyPoint(CommandSourceStack var0, String var1, double var2, double var4, double var6, String var8) {
      if (var1.length() == 1 && CapturePoint.isValidLetter(var1.charAt(0))) {
         char var9 = Character.toUpperCase(var1.charAt(0));
         FLPVServerSupplyPoints.set(var9, var2, var4, var6, var8);
         ServerNetworkHelper.sendSupplyPointsToAll(var0.getServer());
         String var10 = var8 != null && !var8.isBlank() ? " \"" + var8 + "\"" : "";
         var0.sendSuccess(
            () -> Component.literal(
               "§a[FLPV] Пункт снабжения "
                  + var9
                  + var10
                  + " установлен (X: "
                  + (int)var2
                  + ", Z: "
                  + (int)var4
                  + ", Радиус: "
                  + var6
                  + ", Запас: 5000 саплая)"
            ),
            true
         );
         return 1;
      } else {
         var0.sendFailure(Component.literal("Letter must be a single A-Z character."));
         return 0;
      }
   }

   private static int removeSupplyPoint(CommandSourceStack var0, String var1) {
      if (var1.length() == 1 && CapturePoint.isValidLetter(var1.charAt(0))) {
         char var2 = Character.toUpperCase(var1.charAt(0));
         if (FLPVServerSupplyPoints.remove(var2)) {
            ServerNetworkHelper.sendSupplyPointsToAll(var0.getServer());
            var0.sendSuccess(() -> Component.literal("§a[FLPV] Пункт снабжения " + var2 + " удален."), true);
            return 1;
         } else {
            var0.sendFailure(Component.literal("§c[FLPV] Пункт снабжения " + var2 + " не найден."));
            return 0;
         }
      } else {
         var0.sendFailure(Component.literal("Letter must be a single A-Z character."));
         return 0;
      }
   }

   private static int setPointHere(CommandSourceStack var0, String var1, double var2, String var4) {
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("Specify coordinates when running from console."));
         return 0;
      } else {
         ServerPlayer var5 = var0.getPlayer();
         if (var5 == null) {
            var0.sendFailure(Component.literal("No player context."));
            return 0;
         } else {
            return setPoint(var0, var1, var5.getX(), var5.getZ(), var2, var4);
         }
      }
   }

   private static int setPoint(CommandSourceStack var0, String var1, double var2, double var4, double var6, String var8) {
      if (var1.length() == 1 && CapturePoint.isValidLetter(var1.charAt(0))) {
         char var9 = CapturePoint.normalizeLetter(var1.charAt(0));
         FLPVServerPoints.set(var9, var2, var4, var6, var8);
         ServerNetworkHelper.sendPointsToAll(var0.getServer());
         String var10 = var8 != null && !var8.isBlank() ? " \"" + var8 + "\"" : "";
         var0.sendSuccess(() -> Component.literal("FLPV point " + var9 + var10 + " set to " + var2 + ", " + var4 + " with radius " + var6), true);
         return 1;
      } else {
         var0.sendFailure(Component.literal("Letter must be a single A-Z character."));
         return 0;
      }
   }

   private static int removePoint(CommandSourceStack var0, String var1) {
      if (var1.length() == 1 && CapturePoint.isValidLetter(var1.charAt(0))) {
         char var2 = CapturePoint.normalizeLetter(var1.charAt(0));
         if (FLPVServerPoints.remove(var2)) {
            ServerNetworkHelper.sendPointsToAll(var0.getServer());
            var0.sendSuccess(() -> Component.literal("FLPV point " + var2 + " removed."), true);
            return 1;
         } else {
            var0.sendFailure(Component.literal("FLPV point " + var2 + " not found."));
            return 0;
         }
      } else {
         var0.sendFailure(Component.literal("Letter must be a single A-Z character."));
         return 0;
      }
   }

   private static int capturePoint(CommandSourceStack var0, String var1, String var2) {
      if (var1.length() == 1 && CapturePoint.isValidLetter(var1.charAt(0))) {
         char var4 = CapturePoint.normalizeLetter(var1.charAt(0));
         CapturePoint.Owner var3;
         if (!FLPVServerPoints.setOwner(var4, var3 = CapturePoint.Owner.parse(var2))) {
            var0.sendFailure(Component.literal("FLPV point " + var4 + " not found."));
            return 0;
         } else {
            FLPVSupply.resetPoint(var4);
            ServerNetworkHelper.sendPointsToAll(var0.getServer());
            var0.sendSuccess(() -> Component.literal("FLPV point " + var4 + " captured by " + var3.configName() + "."), true);
            return 1;
         }
      } else {
         var0.sendFailure(Component.literal("Letter must be a single A-Z character."));
         return 0;
      }
   }

   private static int setBaseCorner(CommandSourceStack var0, String var1, String var2) {
      ServerPlayer var3;
      try {
         var3 = var0.getPlayerOrException();
      } catch (Exception var12) {
         var0.sendFailure(Component.literal("Run this command as a player."));
         return 0;
      }

      MapBase.Team var4 = MapBase.Team.parse(var1);
      int var5 = var2.equalsIgnoreCase("pos2") ? 2 : 1;
      double var6 = var3.getX();
      double var8 = var3.getZ();
      boolean var10 = FLPVBases.setCorner(var4, var5, var6, var8);
      FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new BasesSyncPacket(FLPVBases.all()));
      String var11 = "Base " + var4.name() + " " + var2 + " = " + (int)var6 + "," + (int)var8 + (var10 ? " (ready)" : " (needs second corner)");
      var0.sendSuccess(() -> Component.literal(var11), true);
      return 1;
   }

   private static int setPlayerTeam(CommandSourceStack var0, ServerPlayer var1, String var2) {
      FLPVTeam var3 = FLPVTeam.parse(var2);
      changeTeam(var1, var3);
      String var4 = var3 == FLPVTeam.NONE
         ? "FLPV team cleared for " + var1.getGameProfile().getName() + "."
         : "FLPV team for " + var1.getGameProfile().getName() + " set to " + var3.configName() + ".";
      var0.sendSuccess(() -> Component.literal(var4), true);
      return 1;
   }

   public static void changeTeam(ServerPlayer var0, FLPVTeam var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (var2 != var1 && var2.isPlayable()) {
         FLPVUnits.removeUnit(var0.getUUID());
      }

      FLPVTeams.setTeam(var0, var1);
      FLPVOnboarding.clearPending(var0.getUUID());
      if (var1 == FLPVTeam.NONE || var1 == FLPVTeam.ADM) {
         FLPVSquads.disconnect(var0);
         if (var1 == FLPVTeam.NONE) {
            FLPVGunKeep.beforeWipe(var0);
            FLPVIdentityLog.inventory(var0, "снята сторона");
            var0.getInventory().clearContent();
            var0.setGameMode(GameType.SPECTATOR);
            if (!var0.hasPermissions(2)) {
               if (!FLPVSpawnZone.sendNewcomer(var0)) {
                  spectatorLocks.put(var0.getUUID(), new FLPVServerEvents.LockedPos(var0.getX(), var0.getY(), var0.getZ()));
               }
            } else {
               spectatorLocks.remove(var0.getUUID());
            }
         } else {
            spectatorLocks.remove(var0.getUUID());
         }

         ServerNetworkHelper.sendSquadsToAll(var0.server);
      }

      ServerNetworkHelper.sendTeamTo(var0);
      ServerNetworkHelper.sendUniformsToAll(var0.server);
      ServerNetworkHelper.sendSquadTo(var0);
   }

   private static int getPlayerTeam(CommandSourceStack var0, ServerPlayer var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var1);
      var0.sendSuccess(() -> Component.literal("FLPV team for " + var1.getGameProfile().getName() + ": " + var2.configName()), false);
      return var2.isPlayable() ? 1 : 0;
   }

   private static int respawnPlayerCommand(CommandSourceStack var0, ServerPlayer var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var1);
      if (!var2.isPlayable()) {
         var0.sendFailure(Component.literal("Player " + var1.getGameProfile().getName() + " does not have a team. Set team first using '/fp team set'."));
         return 0;
      } else {
         double var3 = var1.getX();
         double var5 = var1.getZ();

         for (MapBase var8 : FLPVBases.all()) {
            if (var2 == FLPVTeam.RED && var8.team() == MapBase.Team.RED || var2 == FLPVTeam.BLUE && var8.team() == MapBase.Team.BLUE) {
               var3 = var8.centerX();
               var5 = var8.centerZ();
               break;
            }
         }

         ServerLevel var11 = var1.serverLevel();
         int var12 = (int)Math.floor(var3);
         int var9 = (int)Math.floor(var5);
         int var10 = var11.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var12, var9) + 1;
         var1.teleportTo(var11, var3, var10, var5, var1.getYRot(), var1.getXRot());
         var1.setGameMode(GameType.ADVENTURE);
         var1.setHealth(var1.getMaxHealth());
         var1.getFoodData().setFoodLevel(20);
         var1.removeAllEffects();
         spectatorLocks.remove(var1.getUUID());
         FLPVKits.resetForSpawn(var1);
         var0.sendSuccess(() -> Component.literal("Respawned " + var1.getGameProfile().getName() + " at team base."), true);
         return 1;
      }
   }

   private static int setBaseSpawnCommand(CommandSourceStack var0, String var1) {
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("Specify coordinates when running from console."));
         return 0;
      } else {
         ServerPlayer var2 = var0.getPlayer();
         if (var2 == null) {
            var0.sendFailure(Component.literal("No player context."));
            return 0;
         } else {
            return setBaseSpawnCoordsCommand(var0, var1, var2.getX(), var2.getY(), var2.getZ());
         }
      }
   }

   private static int setBaseSpawnCoordsCommand(CommandSourceStack var0, String var1, double var2, double var4, double var6) {
      FLPVSpawns.setBaseSpawn(var1, var2, var4, var6);
      var0.sendSuccess(
         () -> Component.literal(
            "§aТочка спавна базы для команды §e" + var1.toUpperCase() + " §aуспешно установлена на: " + String.format("%.2f, %.2f, %.2f", var2, var4, var6)
         ),
         true
      );
      return 1;
   }

   private static int setPointSpawnCommand(CommandSourceStack var0, String var1, String var2) {
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("Specify coordinates when running from console."));
         return 0;
      } else {
         ServerPlayer var3 = var0.getPlayer();
         if (var3 == null) {
            var0.sendFailure(Component.literal("No player context."));
            return 0;
         } else {
            return setPointSpawnCoordsCommand(var0, var1, var2, var3.getX(), var3.getY(), var3.getZ());
         }
      }
   }

   private static int setPointSpawnCoordsCommand(CommandSourceStack var0, String var1, String var2, double var3, double var5, double var7) {
      if (var1.length() == 1 && CapturePoint.isValidLetter(var1.charAt(0))) {
         char var9 = CapturePoint.normalizeLetter(var1.charAt(0));
         FLPVSpawns.setPointSpawn(var9, var2, var3, var5, var7);
         var0.sendSuccess(
            () -> Component.literal(
               "§aТочка спавна захвата §e"
                  + var9
                  + " §aдля команды §e"
                  + var2.toUpperCase()
                  + " §aуспешно установлена на: "
                  + String.format("%.2f, %.2f, %.2f", var3, var5, var7)
            ),
            true
         );
         return 1;
      } else {
         var0.sendFailure(Component.literal("Letter must be a single A-Z character."));
         return 0;
      }
   }

   private static MutableComponent chatLine(String var0, Component var1, String var2, String var3) {
      return Component.empty()
         .append(Component.literal(var0).withStyle(Style.EMPTY.withFont(FLPVPlayerText.FONT)))
         .append((Component)(var1 == null ? Component.empty() : var1))
         .append(Component.literal(var2).withStyle(Style.EMPTY.withFont(FLPVPlayerText.FONT)))
         .append(Component.literal("§7: "))
         .append(FLPVPlayerText.of(var3));
   }

   public static String postTag(ServerPlayer var0, FLPVTeam var1, FLPVRanks.Subdivision var2, boolean var3) {
      if (var1.isPlayable() && FLPVCommandRoles.isDeputy(var0.getUUID(), var1)) {
         return "§e[ЗАМ.ГЕНА] ";
      } else if (var1.isPlayable() && FLPVCommandRoles.isGeneral(var0.getUUID(), var1)) {
         return "§e[ГЕН] ";
      } else if (FLPVTeamLeaderManager.isTeamLeader(var0.getUUID())) {
         return "§e[ЛИДЕР] ";
      } else if (var2 != null && var2 != FLPVRanks.Subdivision.NONE) {
         return var3 ? "§a[КМД." + var2.getTag() + "] " : "";
      } else {
         return "";
      }
   }

   public static String rankTag(ServerPlayer var0, FLPVTeam var1) {
      if (!var1.isPlayable()) {
         return "";
      } else {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         if (var2 != null && var2.isPmc()) {
            String var4 = FLPVOrgs.pmcRankName(var0.getUUID());
            return var4.isEmpty() ? "" : (var1 == FLPVTeam.RED ? "§c[" : "§9[") + var4 + "] ";
         } else {
            FLPVRanks.Rank var3 = FLPVLevels.getRank(var0.getUUID());
            return var3 == null ? "" : (var1 == FLPVTeam.RED ? "§c[" : "§9[") + var3.getDisplayName() + "] ";
         }
      }
   }

   @SubscribeEvent
   public static void onServerChat(ServerChatEvent var0) {
      ServerPlayer var1 = var0.getPlayer();
      if (var1 != null && !FLPVAuthStorage.isAuthenticated(var1.getUUID())) {
         var0.setCanceled(true);
      } else {
         String var2 = var0.getRawText();
         MinecraftServer var3 = var1.getServer();
         if (var3 != null) {
            boolean var4 = var1.hasPermissions(2);
            String var5 = var4 ? "§4ADM " : (FLPVMedia.isMedia(var1) ? FLPVMedia.chatTag() : "");
            FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var1.getUUID(), var1.getGameProfile().getName());
            String var7 = var6 != null && var6.firstName != null && !var6.firstName.isBlank()
               ? var6.firstName + (var6.lastName != null && !var6.lastName.isBlank() ? " " + var6.lastName : "")
               : var1.getGameProfile().getName();
            var7 = var7.replaceAll("[§&\\p{Cntrl}]", "");
            String var8 = var7.length() > 40 ? var7.substring(0, 40) : var7;
            FLPVRanks.Subdivision var9 = FLPVUnits.getUnit(var1.getUUID());
            boolean var10 = var9 != null && var9 != FLPVRanks.Subdivision.NONE && FLPVUnits.commanderUnit(var1.getUUID()) == var9;
            String var11 = FLPVOrgs.chatTag(var1.getUUID()) + var8;

            while (!var2.isEmpty() && "=@!".indexOf(var2.charAt(0)) >= 0) {
               var2 = var2.substring(1).trim();
            }

            if (var2.isEmpty()) {
               var0.setCanceled(true);
            } else {
               var0.setCanceled(true);
               FLPVTeam var12 = FLPVTeams.teamOf(var1);
               boolean var13 = FLPVTeamLeaderManager.isTeamLeader(var1.getUUID());
               String var14 = var13 ? "§e" : "§f";
               Component var15 = FLPVPassBadge.mark(var1.getUUID());
               MutableComponent var16 = chatLine(var5 + postTag(var1, var12, var9, var10) + rankTag(var1, var12), var15, var14 + var11, var2);
               boolean var17 = var9 != null && var9 != FLPVRanks.Subdivision.NONE && !var10 && postTag(var1, var12, var9, false).isEmpty();
               String var18 = var1.getGameProfile().getName();
               boolean var19 = !var18.equals(var8);
               MutableComponent var20 = !var17 && !var19
                  ? var16
                  : chatLine(
                     var5 + (var17 ? "§7[" + var9.getTag() + "] " : postTag(var1, var12, var9, var10)) + rankTag(var1, var12),
                     var15,
                     var14 + var11 + (var19 ? " §7(" + var18 + ")" : ""),
                     var2
                  );
               double var21 = 3600.0;

               for (ServerPlayer var24 : var3.getPlayerList().getPlayers()) {
                  if (var24.level() == var1.level() && var24.distanceToSqr(var1) <= var21 && !FLPVIgnore.hides(var24.getUUID(), var1.getUUID())) {
                     var24.sendSystemMessage(var24.hasPermissions(2) ? var20 : var16);
                  }
               }

               FLPVBubbles.said(var1, var2);
            }
         }
      }
   }

   private static int handleMapAutoFitCommand(CommandSourceStack var0) {
      double var1 = (Double)FLPVConfig.MAP_MIN_X.get();
      double var3 = (Double)FLPVConfig.MAP_MIN_Z.get();
      double var5 = (Double)FLPVConfig.MAP_MAX_X.get();
      double var7 = (Double)FLPVConfig.MAP_MAX_Z.get();
      if (var1 > var5) {
         double var9 = var1;
         var1 = var5;
         var5 = var9;
      }

      if (var3 > var7) {
         double var21 = var3;
         var3 = var7;
         var7 = var21;
      }

      double var22 = var5 - var1 + 1.0;
      double var11 = var7 - var3 + 1.0;
      FLPVConfig.MAP_MIN_X.set(var1);
      FLPVConfig.MAP_MIN_Z.set(var3);
      FLPVConfig.MAP_MAX_X.set(var5);
      FLPVConfig.MAP_MAX_Z.set(var7);
      FLPVConfig.SPEC.save();
      FLPVServerData.reload(var0.getServer());
      ServerNetworkHelper.sendMapToAll(var0.getServer());
      double var13 = var1;
      double var15 = var3;
      double var17 = var5;
      double var19 = var7;
      var0.sendSuccess(
         () -> Component.literal(
            String.format(
               "§6[FLPV] §aТекущие границы карты (point1 / point2):\n§aX: [%.0f .. %.0f], Z: [%.0f .. %.0f] (Размер: %.0f x %.0f блоков).\n§eУстановите точки через §6/fp point1 §eи §6/fp point2§e, затем запустите §6/fp map render§e.",
               var13,
               var17,
               var15,
               var19,
               var22,
               var11
            )
         ),
         true
      );
      return 1;
   }

   private static int setMapPoint(CommandSourceStack var0, boolean var1, Double var2, Double var3) {
      ServerPlayer var4 = var0.getPlayer();
      if (var4 != null || var2 != null && var3 != null) {
         double var5 = var2 != null ? var2 : var4.getX();
         double var7 = var3 != null ? var3 : var4.getZ();
         if (var1) {
            p1X = var5;
            p1Z = var7;
            FLPVConfig.MAP_MIN_X.set(var5);
            FLPVConfig.MAP_MIN_Z.set(var7);
            FLPVConfig.SPEC.save();
            var0.sendSuccess(
               () -> Component.literal(
                  String.format("§6[FLPV] §aТочка 1 (point1): X=%.1f, Z=%.1f установлена! Теперь установите точку 2 через §e/fp map point2§a.", var5, var7)
               ),
               true
            );
         } else {
            double var9 = p1X != null ? p1X : (Double)FLPVConfig.MAP_MIN_X.get();
            double var11 = p1Z != null ? p1Z : (Double)FLPVConfig.MAP_MIN_Z.get();
            double var13 = Math.min(var9, var5);
            double var15 = Math.max(var9, var5);
            double var17 = Math.min(var11, var7);
            double var19 = Math.max(var11, var7);
            FLPVConfig.MAP_MIN_X.set(var13);
            FLPVConfig.MAP_MAX_X.set(var15);
            FLPVConfig.MAP_MIN_Z.set(var17);
            FLPVConfig.MAP_MAX_Z.set(var19);
            FLPVConfig.SPEC.save();
            FLPVServerData.reload(var0.getServer());
            ServerNetworkHelper.sendMapToAll(var0.getServer());
            double var21 = var15 - var13;
            double var23 = var19 - var17;
            var0.sendSuccess(
               () -> Component.literal(
                  String.format(
                     "§6[FLPV] §aТочка 2 (point2): X=%.1f, Z=%.1f установлена! Границы карты: X=[%.0f..%.0f], Z=[%.0f..%.0f] (%.0fx%.0f блоков).\n§eЗапуск полного рендера карты...",
                     var5,
                     var7,
                     var13,
                     var15,
                     var17,
                     var19,
                     var21,
                     var23
                  )
               ),
               true
            );
            renderMapCommand(var0, 64, false, false);
         }

         return 1;
      } else {
         var0.sendFailure(Component.literal("§cКоманду нужно выполнить от игрока или указать X Z."));
         return 0;
      }
   }

   private static int renderMapCommand(CommandSourceStack var0, int var1, boolean var2, boolean var3) {
      if (activeRenderTask != null) {
         var0.sendFailure(Component.literal("§6[FLPV] §cРендеринг карты уже запущен! Дождитесь завершения текущей генерации."));
         return 0;
      } else if (var3 && !Files.exists(FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("map.png"))) {
         var0.sendFailure(Component.literal("§6[FLPV] §cФайл map.png не найден. Запустите сначала полный рендеринг: /fp map render"));
         return 0;
      } else {
         activeRenderTask = new FLPVServerEvents.MapRenderTask(var0, var1, var2, var3);
         String var6 = var3 ? "плавное восстановление (патч) карты" : (var2 ? "тестовый рендеринг 512х512" : "плавный асинхронный рендеринг карты");
         var0.sendSuccess(() -> Component.literal("§6[FLPV] §eНачался " + var6 + " (" + activeRenderTask.totalChunks + " чанков)..."), true);
         int var7 = Math.max(1, (int)Math.round(activeRenderTask.totalChunks / 200.0 / 60.0));
         var0.sendSuccess(
            () -> Component.literal(
               "§6[FLPV] §7Ориентир: около " + var7 + " мин. Ход: /fp map status, отмена: /fp map cancel. Сервер при этом работает как обычно."
            ),
            false
         );
         return 1;
      }
   }

   private static void tickMapRenderer() {
      FLPVServerEvents.MapRenderTask var0 = activeRenderTask;
      if (var0 != null && !var0.finishing) {
         try {
            tickMapRendererInner();
         } catch (Throwable var4) {
            Throwable var1 = var4;
            FLPV.LOGGER.error("[FLPV] map render failed", var4);
            activeRenderTask = null;

            try {
               var0.source.sendFailure(Component.literal("§6[FLPV] §cРендер карты остановлен из-за ошибки: " + var1));
            } catch (Throwable var3) {
            }
         }
      }
   }

   private static void tickMapRendererInner() {
      if (activeRenderTask != null) {
         FLPVServerEvents.MapRenderTask var0 = activeRenderTask;
         long var1 = System.nanoTime();
         boolean var3 = var0.source.getServer().getAverageTickTime() > 45.0F;
         long var4 = var3 ? 1000000L : 3000000L;
         var0.reads.entrySet().removeIf(var1x -> {
            if (!var1x.getValue().isDone()) {
               return false;
            } else {
               if (var1x.getValue().getNow(false)) {
                  var0.chunksRendered++;
               } else {
                  var0.notOnDisk.add(var1x.getKey());
               }

               return true;
            }
         });
         Iterator var6 = var0.activeLoads.entrySet().iterator();

         while (var6.hasNext() && System.nanoTime() - var1 <= var4) {
            Entry var7 = (Entry)var6.next();
            FLPVServerEvents.ChunkCoord var8 = (FLPVServerEvents.ChunkCoord)var7.getKey();
            CompletableFuture var9 = (CompletableFuture)var7.getValue();
            if (!var9.isDone()) {
               int var10 = var0.retryCounts.getOrDefault(var8, 0) + 1;
               var0.retryCounts.put(var8, var10);
               if (var10 > 80) {
                  var6.remove();
                  var0.chunksRendered++;
               }
            } else {
               var6.remove();
               boolean var24 = false;

               try {
                  if (var9.getNow(null) instanceof Either var12) {
                     Optional var13 = var12.left();
                     if (var13.isPresent() && var13.get() instanceof ChunkAccess var14) {
                        renderChunkPixels(var0, var14, var8.x, var8.z);
                        var0.chunksRendered++;
                        var24 = true;
                     }
                  }
               } catch (Exception var16) {
                  FLPV.LOGGER.error("[FLPV] Exception reading chunk future for {}, {}", new Object[]{var8.x, var8.z, var16});
               }

               if (!var24) {
                  var0.chunksRendered++;
               }
            }
         }

         while (var0.activeLoads.size() < (var3 ? 1 : 2) && !var0.notOnDisk.isEmpty()) {
            FLPVServerEvents.ChunkCoord var17 = var0.notOnDisk.poll();
            var0.activeLoads.put(var17, var0.level.getChunkSource().getChunkFuture(var17.x, var17.z, ChunkStatus.FULL, true));
         }

         int var18 = Math.max(4, Math.min(var0.rowsPerTick, 256) / (var3 ? 10 : 5));

         while (var0.nextChunkIndex < var0.pendingChunks.size() && System.nanoTime() - var1 < var4) {
            FLPVServerEvents.ChunkCoord var19 = var0.pendingChunks.get(var0.nextChunkIndex);
            LevelChunk var21 = var0.level.getChunkSource().getChunkNow(var19.x, var19.z);
            if (var21 != null) {
               var0.nextChunkIndex++;
               renderChunkPixels(var0, var21, var19.x, var19.z);
               var0.chunksRendered++;
            } else {
               if (var0.reads.size() >= var18) {
                  break;
               }

               var0.nextChunkIndex++;
               var0.reads.put(var19, var0.disk.paint(var19.x, var19.z, MAP_ENCODER, var2 -> renderChunkPixels(var0, var2, var19.x, var19.z)));
            }
         }

         var0.tickCounter++;
         int var20 = (int)Math.round((double)var0.chunksRendered / var0.totalChunks * 100.0);
         if (var0.chunksRendered > 0) {
            int var22 = (var0.chunksRendered - 1) * 100 / var0.totalChunks;
            int var25 = var0.chunksRendered * 100 / var0.totalChunks;
            if (var0.chunksRendered == 1 || var25 / 5 > var22 / 5 || var0.chunksRendered >= var0.totalChunks) {
               FLPV.LOGGER.info("[FLPV] Рендеринг карты: {}% ({}/{})", new Object[]{var25, var0.chunksRendered, var0.totalChunks});
            }
         }

         if (var0.tickCounter % 10 == 0 || var0.chunksRendered >= var0.totalChunks) {
            byte var23 = 10;
            int var26 = var20 / 10;
            StringBuilder var27 = new StringBuilder("§8[");

            for (int var28 = 0; var28 < var23; var28++) {
               if (var28 < var26) {
                  var27.append("§a|");
               } else {
                  var27.append("§7.");
               }
            }

            var27.append("§8]");
            MutableComponent var29 = Component.literal(
               "§6[FLPV] §eРендеринг: " + var27.toString() + " §a" + var20 + "% (" + var0.chunksRendered + "/" + var0.totalChunks + ")"
            );
            if (var0.source.getEntity() instanceof ServerPlayer var31) {
               var31.sendSystemMessage(var29, true);
            }
         }

         if (var0.chunksRendered >= var0.totalChunks && var0.activeLoads.isEmpty() && var0.reads.isEmpty() && var0.notOnDisk.isEmpty()) {
            startMapFinish(var0);
         }
      }
   }

   private static void startMapFinish(FLPVServerEvents.MapRenderTask var0) {
      var0.finishing = true;
      MinecraftServer var1 = var0.source.getServer();
      var0.source
         .sendSuccess(
            () -> Component.literal("§6[FLPV] §eЧанки собраны (" + var0.width + "x" + var0.height + "). Кодирую картинку в фоне, сервер не останавливается."),
            true
         );
      MAP_ENCODER.execute(() -> {
         String var2 = null;
         String var3 = "";

         try {
            var3 = finishMapImage(var0, var1);
         } catch (Throwable var6) {
            FLPV.LOGGER.error("[FLPV] map encode failed", var6);
            var2 = String.valueOf(var6);
         }

         String var4 = var2;
         String var5 = var3;
         var1.execute(() -> completeMapRender(var0, var1, var4, var5));
      });
   }

   private static String finishMapImage(FLPVServerEvents.MapRenderTask var0, MinecraftServer var1) throws Exception {
      int var2 = var0.width;
      int var3 = var0.height;
      short[] var4 = var0.heightBuffer;

      for (int var5 = 0; var5 < var3; var5++) {
         for (int var6 = 0; var6 < var2; var6++) {
            int var7 = var6 + var5 * var2;
            if (!var0.isPatch || var0.renderedPixels[var7]) {
               short var8 = var4[var7];
               if (var8 != -32768) {
                  short var9 = var6 > 0 ? var4[var7 - 1] : var8;
                  short var10 = var6 < var2 - 1 ? var4[var7 + 1] : var8;
                  short var11 = var5 > 0 ? var4[var7 - var2] : var8;
                  short var12 = var5 < var3 - 1 ? var4[var7 + var2] : var8;
                  if (var9 == -32768) {
                     var9 = var8;
                  }

                  if (var10 == -32768) {
                     var10 = var8;
                  }

                  if (var11 == -32768) {
                     var11 = var8;
                  }

                  if (var12 == -32768) {
                     var12 = var8;
                  }

                  double var13 = (var10 - var9) * 0.5 + (var12 - var11) * 0.5;
                  double var15 = 1.0 + var13 * 0.11;
                  int var17 = Math.max(Math.abs(var10 - var9), Math.abs(var12 - var11));
                  if (var17 > 2) {
                     var15 *= 1.0 - Math.min(0.18, (var17 - 2) * 0.035);
                  }

                  var15 = Math.max(0.55, Math.min(1.45, var15));
                  var0.rgbBuffer[var7] = adjustColorBrightness(var0.rgbBuffer[var7], var15);
               }
            }
         }
      }

      if (!var0.isPatch) {
         sharpen(var0.rgbBuffer, var2, var3, 0.35F);
      }

      DataBufferInt var18 = new DataBufferInt(var0.rgbBuffer, var0.rgbBuffer.length);
      WritableRaster var19 = Raster.createPackedRaster(var18, var2, var3, var2, new int[]{16711680, 65280, 255}, null);
      BufferedImage var20 = new BufferedImage(new DirectColorModel(24, 16711680, 65280, 255), var19, false, null);
      byte[] var21 = encodeMapPng(var20);
      byte[] var22 = var21;
      String var23 = var2 + "x" + var3;
      int var24 = Math.max(var2, var3);
      if (var24 > mapSharedMaxSide) {
         int var25 = (var24 + mapSharedMaxSide - 1) / mapSharedMaxSide;
         BufferedImage var26 = boxDownscale(var0.rgbBuffer, var2, var3, var25);
         sharpenImage(var26, 0.3F);
         var22 = encodeMapPng(var26);
         var23 = var26.getWidth() + "x" + var26.getHeight();
      }

      writeMapCopies(var1, var21, var22);
      return String.format(Locale.ROOT, "Файл %.1f МБ, игрокам уходит %.1f МБ (%s).", var21.length / 1048576.0, var22.length / 1048576.0, var23);
   }

   private static List<Path> mapFolders(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();
      var1.add(FMLPaths.CONFIGDIR.get().resolve("flpv"));

      try {
         var1.add(FMLPaths.GAMEDIR.get().resolve("flpv"));
      } catch (Throwable var4) {
      }

      try {
         if (var0 != null) {
            var1.add(var0.getWorldPath(LevelResource.ROOT).resolve("flpv"));
         }
      } catch (Throwable var3) {
      }

      return var1;
   }

   private static void writeMapCopies(MinecraftServer var0, byte[] var1, byte[] var2) throws Exception {
      boolean var3 = true;

      for (Path var5 : mapFolders(var0)) {
         try {
            Files.createDirectories(var5);
            if (var1 != null) {
               writeMapFile(var5.resolve("map.png"), var1);
            }

            writeMapFile(var5.resolve("client_map.png"), var2);
         } catch (Exception var7) {
            if (var3) {
               throw var7;
            }
         }

         var3 = false;
      }
   }

   private static int mapReshareCommand(CommandSourceStack var0) {
      if (activeRenderTask != null) {
         var0.sendFailure(Component.literal("§6[FLPV] §cСейчас идёт рендер карты, дождитесь конца."));
         return 0;
      } else {
         Path var1 = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("map.png");
         if (!Files.isRegularFile(var1)) {
            var0.sendFailure(Component.literal("§6[FLPV] §cФайл config/flpv/map.png не найден: сначала отрендерите карту (/fp map render)."));
            return 0;
         } else {
            MinecraftServer var2 = var0.getServer();
            var0.sendSuccess(() -> Component.literal("§6[FLPV] §eГотовлю уменьшенную картинку для игроков в фоне, сервер не останавливается."), true);
            MAP_ENCODER.execute(
               () -> {
                  String var3 = null;
                  String var4 = "";

                  try {
                     BufferedImage var5 = ImageIO.read(var1.toFile());
                     if (var5 == null) {
                        throw new IOException("map.png не читается как картинка");
                     }

                     int var6 = var5.getWidth();
                     int var7 = var5.getHeight();
                     int var8 = Math.max(var6, var7);
                     String var10 = var6 + "x" + var7;
                     byte[] var9;
                     if (var8 > mapSharedMaxSide) {
                        int var11 = (var8 + mapSharedMaxSide - 1) / mapSharedMaxSide;
                        int[] var12 = var5.getRGB(0, 0, var6, var7, null, 0, var6);
                        BufferedImage var13 = boxDownscale(var12, var6, var7, var11);
                        var9 = encodeMapPng(var13);
                        var10 = var13.getWidth() + "x" + var13.getHeight();
                     } else {
                        var9 = Files.readAllBytes(var1);
                     }

                     writeMapCopies(var2, null, var9);
                     var4 = String.format(
                        Locale.ROOT, "Игрокам уходит %.1f МБ (%s) вместо %.1f МБ.", var9.length / 1048576.0, var10, Files.size(var1) / 1048576.0
                     );
                  } catch (Throwable var14) {
                     FLPV.LOGGER.error("[FLPV] map reshare failed", var14);
                     var3 = String.valueOf(var14);
                  }

                  String var15 = var3;
                  String var16 = var4;
                  var2.execute(() -> {
                     if (var15 != null) {
                        var0.sendFailure(Component.literal("§6[FLPV] §cНе удалось: " + var15));
                     } else {
                        FLPVServerData.reload(var2);
                        ServerNetworkHelper.sendMapToAll(var2);
                        var0.sendSuccess(() -> Component.literal("§6[FLPV] §aКартинка для игроков обновлена. " + var16), true);
                     }
                  });
               }
            );
            return 1;
         }
      }
   }

   private static void sharpen(int[] var0, int var1, int var2, float var3) {
      if (var1 >= 3 && var2 >= 3) {
         int[] var4 = new int[var1];
         int[] var5 = new int[var1];
         System.arraycopy(var0, 0, var4, 0, var1);

         for (int var6 = 1; var6 < var2 - 1; var6++) {
            System.arraycopy(var0, var6 * var1, var5, 0, var1);

            for (int var7 = 1; var7 < var1 - 1; var7++) {
               int var8 = var5[var7];
               int var9 = var4[var7];
               int var10 = var0[(var6 + 1) * var1 + var7];
               int var11 = var5[var7 + 1];
               int var12 = var5[var7 - 1];
               int var13 = sharpChannel(var8 >> 16 & 0xFF, (var9 >> 16 & 0xFF) + (var10 >> 16 & 0xFF) + (var11 >> 16 & 0xFF) + (var12 >> 16 & 0xFF), var3);
               int var14 = sharpChannel(var8 >> 8 & 0xFF, (var9 >> 8 & 0xFF) + (var10 >> 8 & 0xFF) + (var11 >> 8 & 0xFF) + (var12 >> 8 & 0xFF), var3);
               int var15 = sharpChannel(var8 & 0xFF, (var9 & 0xFF) + (var10 & 0xFF) + (var11 & 0xFF) + (var12 & 0xFF), var3);
               var0[var6 * var1 + var7] = var13 << 16 | var14 << 8 | var15;
            }

            int[] var16 = var4;
            var4 = var5;
            var5 = var16;
         }
      }
   }

   private static int sharpChannel(int var0, int var1, float var2) {
      float var3 = (var0 * 4.0F + var1) / 8.0F;
      float var4 = var0 - var3;
      float var5 = Math.max(0.0F, Math.min(1.0F, (Math.abs(var4) - 3.0F) / 8.0F));
      return Math.max(0, Math.min(255, Math.round(var0 + var2 * var4 * 2.0F * var5)));
   }

   private static void sharpenImage(BufferedImage var0, float var1) {
      int var2 = var0.getWidth();
      int var3 = var0.getHeight();
      int[] var4 = var0.getRGB(0, 0, var2, var3, null, 0, var2);
      sharpen(var4, var2, var3, var1);
      var0.setRGB(0, 0, var2, var3, var4, 0, var2);
   }

   private static byte[] encodeMapPng(BufferedImage var0) throws IOException {
      ByteArrayOutputStream var1 = new ByteArrayOutputStream(Math.max(65536, var0.getWidth() * var0.getHeight() / 4));
      if (!ImageIO.write(var0, "png", var1)) {
         throw new IOException("no PNG writer");
      } else {
         return var1.toByteArray();
      }
   }

   private static void writeMapFile(Path var0, byte[] var1) throws IOException {
      Path var2 = var0.resolveSibling(var0.getFileName() + ".tmp");
      Files.write(var2, var1);

      try {
         Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException var4) {
         Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static BufferedImage boxDownscale(int[] var0, int var1, int var2, int var3) {
      int var4 = Math.max(1, var1 / var3);
      int var5 = Math.max(1, var2 / var3);
      BufferedImage var6 = new BufferedImage(var4, var5, 1);
      int[] var7 = new int[var4];

      for (int var8 = 0; var8 < var5; var8++) {
         for (int var9 = 0; var9 < var4; var9++) {
            int var10 = 0;
            int var11 = 0;
            int var12 = 0;
            int var13 = 0;

            for (int var14 = 0; var14 < var3; var14++) {
               int var15 = var8 * var3 + var14;
               if (var15 >= var2) {
                  break;
               }

               for (int var16 = 0; var16 < var3; var16++) {
                  int var17 = var9 * var3 + var16;
                  if (var17 >= var1) {
                     break;
                  }

                  int var18 = var0[var17 + var15 * var1];
                  var10 += var18 >> 16 & 0xFF;
                  var11 += var18 >> 8 & 0xFF;
                  var12 += var18 & 0xFF;
                  var13++;
               }
            }

            var7[var9] = var13 == 0 ? 0 : var10 / var13 << 16 | var11 / var13 << 8 | var12 / var13;
         }

         var6.setRGB(0, var8, var4, 1, var7, 0, var4);
      }

      return var6;
   }

   private static void completeMapRender(FLPVServerEvents.MapRenderTask var0, MinecraftServer var1, String var2, String var3) {
      activeRenderTask = null;
      if (var2 != null) {
         var0.source.sendFailure(Component.literal("§6[FLPV] §cОшибка при сохранении карты: " + var2));
      } else {
         try {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
               try {
                  Class var0x = Class.forName("com.flpv.client.FLPVClientData");
                  var0x.getMethod("tryLoadLocalMap").invoke(null);
               } catch (Throwable var1x) {
               }
            });
         } catch (Throwable var8) {
         }

         FLPVServerData.reload(var1);
         ServerNetworkHelper.sendMapToAll(var1);
         String var4 = var0.isTest
            ? "Тестовая карта (512x512) успешно отрендерена!"
            : "Карта успешно отрендерена (" + var0.width + "x" + var0.height + ")! " + var3;
         var0.source.sendSuccess(() -> Component.literal("§6[FLPV] §a" + var4), true);
         Entity var5 = var0.source.getEntity();

         for (ServerPlayer var7 : var1.getPlayerList().getPlayers()) {
            if (var7 != var5) {
               var7.sendSystemMessage(Component.literal("§6[FLPV] §aКарта обновлена: через несколько секунд она появится в КПК."));
            }
         }
      }
   }

   private static int mapStatusCommand(CommandSourceStack var0) {
      FLPVServerEvents.MapRenderTask var1 = activeRenderTask;
      if (var1 == null) {
         var0.sendSuccess(() -> Component.literal("§6[FLPV] §7Рендер карты не запущен."), false);
         return 1;
      } else {
         int var2 = var1.totalChunks == 0 ? 100 : (int)Math.round(100.0 * var1.chunksRendered / var1.totalChunks);
         var0.sendSuccess(
            () -> Component.literal(
               "§6[FLPV] §eРендер карты "
                  + var1.width
                  + "x"
                  + var1.height
                  + ": "
                  + (var1.finishing ? "кодирую картинку" : var2 + "% (" + var1.chunksRendered + "/" + var1.totalChunks + " чанков)")
            ),
            false
         );
         return 1;
      }
   }

   private static int mapCancelCommand(CommandSourceStack var0) {
      FLPVServerEvents.MapRenderTask var1 = activeRenderTask;
      if (var1 == null) {
         var0.sendFailure(Component.literal("§6[FLPV] §cРендер карты не запущен."));
         return 0;
      } else if (var1.finishing) {
         var0.sendFailure(Component.literal("§6[FLPV] §cКартинка уже кодируется, дождитесь конца (до минуты)."));
         return 0;
      } else {
         activeRenderTask = null;
         var0.sendSuccess(() -> Component.literal("§6[FLPV] §eРендер карты отменён."), true);
         return 1;
      }
   }

   private static void renderChunkPixels(FLPVServerEvents.MapRenderTask var0, ChunkAccess var1, int var2, int var3) {
      int var4 = (int)Math.floor((var2 * 16 - var0.minX) * var0.width / (var0.maxX - var0.minX));
      int var5 = (int)Math.ceil((var2 * 16 + 16 - var0.minX) * var0.width / (var0.maxX - var0.minX));
      var4 = Math.max(0, Math.min(var0.width - 1, var4));
      var5 = Math.max(0, Math.min(var0.width, var5));
      int var6 = (int)Math.floor((var3 * 16 - var0.minZ) * var0.height / (var0.maxZ - var0.minZ));
      int var7 = (int)Math.ceil((var3 * 16 + 16 - var0.minZ) * var0.height / (var0.maxZ - var0.minZ));
      var6 = Math.max(0, Math.min(var0.height - 1, var6));
      var7 = Math.max(0, Math.min(var0.height, var7));
      MutableBlockPos var8 = new MutableBlockPos();

      for (int var9 = var6; var9 < var7; var9++) {
         int var10 = mapPixelToBlock(var0.minZ, var0.maxZ, var0.height, var9);

         for (int var11 = var4; var11 < var5; var11++) {
            int var12 = mapPixelToBlock(var0.minX, var0.maxX, var0.width, var11);
            int var13 = var12 >> 4;
            int var14 = var10 >> 4;
            if (var13 == var2 && var14 == var3) {
               int var15 = var1.getHeight(Types.WORLD_SURFACE, var12 & 15, var10 & 15);
               var8.set(var12, var15, var10);

               BlockState var16;
               for (var16 = var1.getBlockState(var8);
                  var8.getY() > var0.level.getMinBuildHeight() && (var16.isAir() || var16.getMapColor(var1, var8) == MapColor.NONE);
                  var16 = var1.getBlockState(var8)
               ) {
                  var8.setY(var8.getY() - 1);
               }

               int var17 = getBlockColor(var0.level, var1, var16, var8);
               int var18 = var11 + var9 * var0.width;
               var0.rgbBuffer[var18] = var17;
               var0.heightBuffer[var18] = (short)var8.getY();
               if (var0.isPatch) {
                  var0.renderedPixels[var18] = true;
               }
            }
         }
      }
   }

   private static int mapPixelToBlock(double var0, double var2, int var4, int var5) {
      double var6 = var0 + (double)var5 / var4 * (var2 - var0);
      double var8 = Math.rint(var6);
      if (Math.abs(var6 - var8) < 1.0E-7) {
         var6 = var8;
      }

      return (int)Math.floor(var6);
   }

   private static int getInterpolatedGrassColor(double var0, double var2) {
      var0 = Math.max(0.0, Math.min(1.0, var0));
      var2 = Math.max(0.0, Math.min(1.0, var2));
      double var4 = 138.0;
      double var6 = 182.0;
      double var8 = 137.0;
      double var10 = 197.0;
      double var12 = 199.0;
      double var14 = 128.0;
      double var16 = 121.0;
      double var18 = 192.0;
      double var20 = 90.0;
      double var22 = var10 * (1.0 - var2) + var16 * var2;
      double var24 = var12 * (1.0 - var2) + var18 * var2;
      double var26 = var14 * (1.0 - var2) + var20 * var2;
      int var28 = (int)Math.round(var4 * (1.0 - var0) + var22 * var0);
      int var29 = (int)Math.round(var6 * (1.0 - var0) + var24 * var0);
      int var30 = (int)Math.round(var8 * (1.0 - var0) + var26 * var0);
      return var28 << 16 | var29 << 8 | var30;
   }

   private static int getInterpolatedFoliageColor(double var0, double var2) {
      var0 = Math.max(0.0, Math.min(1.0, var0));
      var2 = Math.max(0.0, Math.min(1.0, var2));
      double var4 = 128.0;
      double var6 = 167.0;
      double var8 = 85.0;
      double var10 = 197.0;
      double var12 = 199.0;
      double var14 = 128.0;
      double var16 = 72.0;
      double var18 = 181.0;
      double var20 = 24.0;
      double var22 = var10 * (1.0 - var2) + var16 * var2;
      double var24 = var12 * (1.0 - var2) + var18 * var2;
      double var26 = var14 * (1.0 - var2) + var20 * var2;
      int var28 = (int)Math.round(var4 * (1.0 - var0) + var22 * var0);
      int var29 = (int)Math.round(var6 * (1.0 - var0) + var24 * var0);
      int var30 = (int)Math.round(var8 * (1.0 - var0) + var26 * var0);
      return var28 << 16 | var29 << 8 | var30;
   }

   private static boolean isNaturalBlock(BlockState var0) {
      net.minecraft.world.level.block.Block var1 = var0.getBlock();
      return var1 instanceof LeavesBlock
         ? true
         : var1 == Blocks.GRASS_BLOCK
            || var1 == Blocks.GRASS
            || var1 == Blocks.TALL_GRASS
            || var1 == Blocks.FERN
            || var1 == Blocks.LARGE_FERN
            || var1 == Blocks.VINE
            || var1 == Blocks.DIRT
            || var1 == Blocks.COARSE_DIRT
            || var1 == Blocks.ROOTED_DIRT
            || var1 == Blocks.MUD
            || var1 == Blocks.CLAY
            || var1 == Blocks.SAND
            || var1 == Blocks.RED_SAND
            || var1 == Blocks.GRAVEL
            || var1 == Blocks.STONE
            || var1 == Blocks.DEEPSLATE
            || var1 == Blocks.ANDESITE
            || var1 == Blocks.DIORITE
            || var1 == Blocks.GRANITE
            || var1 == Blocks.WATER
            || var1 == Blocks.SANDSTONE
            || var1 == Blocks.RED_SANDSTONE;
   }

   private static int getSingleBlockColor(ServerLevel var0, ChunkAccess var1, BlockState var2, BlockPos var3) {
      net.minecraft.world.level.block.Block var4 = var2.getBlock();
      if (var4 != Blocks.WATER) {
         if (var4 == Blocks.GRASS_BLOCK
            || var4 == Blocks.GRASS
            || var4 == Blocks.TALL_GRASS
            || var4 == Blocks.FERN
            || var4 == Blocks.LARGE_FERN
            || var4 == Blocks.VINE) {
            Biome var16 = (Biome)var1.getNoiseBiome(var3.getX() >> 2, var3.getY() >> 2, var3.getZ() >> 2).value();
            Optional var18 = var16.getSpecialEffects().getGrassColorOverride();
            if (var18.isPresent()) {
               return (Integer)var18.get();
            } else {
               double var20 = var16.getModifiedClimateSettings().temperature();
               double var22 = var16.getModifiedClimateSettings().downfall();
               return getInterpolatedGrassColor(var20, var22);
            }
         } else if (!(var4 instanceof LeavesBlock)
            && var4 != Blocks.OAK_LEAVES
            && var4 != Blocks.SPRUCE_LEAVES
            && var4 != Blocks.BIRCH_LEAVES
            && var4 != Blocks.JUNGLE_LEAVES
            && var4 != Blocks.ACACIA_LEAVES
            && var4 != Blocks.DARK_OAK_LEAVES
            && var4 != Blocks.MANGROVE_LEAVES
            && var4 != Blocks.AZALEA_LEAVES
            && var4 != Blocks.FLOWERING_AZALEA_LEAVES) {
            if (var4 == Blocks.WHEAT || var4 == Blocks.HAY_BLOCK) {
               int var15 = var3.getX() * 31 + var3.getZ() * 17 & 7;
               return 14071140 + (var15 << 16 | var15 << 8);
            } else if (var4 == Blocks.CARROTS || var4 == Blocks.POTATOES || var4 == Blocks.BEETROOTS || var4 instanceof CropBlock) {
               return 13151840;
            } else if (var4 == Blocks.FARMLAND) {
               int var14 = var3.getX() * 13 + var3.getZ() * 29 & 3;
               return 4008990 + (var14 << 16 | var14 << 8 | var14);
            } else if (var4 == Blocks.DIRT
               || var4 == Blocks.COARSE_DIRT
               || var4 == Blocks.ROOTED_DIRT
               || var4 == Blocks.PODZOL
               || var4 == Blocks.MUD
               || var4 == Blocks.MUDDY_MANGROVE_ROOTS) {
               int var13 = var3.getX() * 11 + var3.getZ() * 19 & 3;
               return 4863784 + (var13 << 16 | var13 << 8 | var13);
            } else {
               return var4 == Blocks.DIRT_PATH ? 8942416 : var2.getMapColor(var1, var3).col;
            }
         } else {
            int var12;
            if (var4 == Blocks.SPRUCE_LEAVES) {
               var12 = 6396257;
            } else if (var4 == Blocks.BIRCH_LEAVES) {
               var12 = 8431445;
            } else {
               Biome var17 = (Biome)var1.getNoiseBiome(var3.getX() >> 2, var3.getY() >> 2, var3.getZ() >> 2).value();
               Optional var19 = var17.getSpecialEffects().getFoliageColorOverride();
               if (var19.isPresent()) {
                  var12 = (Integer)var19.get();
               } else {
                  double var21 = var17.getModifiedClimateSettings().temperature();
                  double var10 = var17.getModifiedClimateSettings().downfall();
                  var12 = getInterpolatedFoliageColor(var21, var10);
               }
            }

            return adjustColorBrightness(var12, 0.8);
         }
      } else {
         Biome var6 = (Biome)var1.getNoiseBiome(var3.getX() >> 2, var3.getY() >> 2, var3.getZ() >> 2).value();
         int var7 = var6.getSpecialEffects().getWaterColor();
         MutableBlockPos var8 = new MutableBlockPos(var3.getX(), var3.getY(), var3.getZ());

         int var5;
         for (var5 = 0; var8.getY() > var0.getMinBuildHeight() && var1.getBlockState(var8).getBlock() == Blocks.WATER && var5 < 15; var5++) {
            var8.setY(var8.getY() - 1);
         }

         double var9 = 1.15 - Math.min(var5, 8) * 0.07;
         return adjustColorBrightness(var7, var9);
      }
   }

   private static int getBlockColor(ServerLevel var0, ChunkAccess var1, BlockState var2, BlockPos var3) {
      return getSingleBlockColor(var0, var1, var2, var3);
   }

   private static int adjustColorBrightness(int var0, double var1) {
      int var3 = var0 >> 16 & 0xFF;
      int var4 = var0 >> 8 & 0xFF;
      int var5 = var0 & 0xFF;
      var3 = Math.max(0, Math.min(255, (int)(var3 * var1)));
      var4 = Math.max(0, Math.min(255, (int)(var4 * var1)));
      var5 = Math.max(0, Math.min(255, (int)(var5 * var1)));
      return var3 << 16 | var4 << 8 | var5;
   }

   private static MapBase getTeamBase(FLPVTeam var0) {
      for (MapBase var2 : FLPVBases.all()) {
         if (var0 == FLPVTeam.RED && var2.team() == MapBase.Team.RED || var0 == FLPVTeam.BLUE && var2.team() == MapBase.Team.BLUE) {
            return var2;
         }
      }

      return null;
   }

   public static int getProtectionHeight() {
      try {
         return (Integer)FLPVConfig.PROTECTION_HEIGHT.get();
      } catch (Exception var1) {
         return 20;
      }
   }

   public static void setProtectionHeight(int var0) {
      FLPVConfig.PROTECTION_HEIGHT.set(var0);
      FLPVConfig.SPEC.save();
   }

   public static boolean isProtectedBlock(BlockPos var0) {
      if (var0 == null) {
         return false;
      } else {
         int var1 = getProtectionHeight();
         return var0.getY() <= var1 ? true : isInAnyBase(var0.getX(), var0.getZ());
      }
   }

   public static boolean canBypassProtection(Entity var0) {
      return !(var0 instanceof Player var1) ? false : var1.isCreative() && (var1.hasPermissions(2) || FLPVAdventureMode.allowed(var1.getUUID()));
   }

   public static boolean isInsideAnyBase(double var0, double var2) {
      for (MapBase var5 : FLPVBases.all()) {
         if (var0 >= var5.minX() && var0 <= var5.maxX() && var2 >= var5.minZ() && var2 <= var5.maxZ()) {
            return true;
         }
      }

      return false;
   }

   public static boolean isInAnyBase(double var0, double var2) {
      return isInsideAnyBase(var0, var2);
   }

   @SubscribeEvent
   public static void onBlockBreak(BreakEvent var0) {
      BlockPos var1 = var0.getPos();
      if (!FLPVFactoryScaffolds.breakDecided(var0)) {
         if (FLPVFactoryCobwebs.breakableHere(var0.getLevel(), var1)) {
            if (!FLPVFactoryCobwebs.cutsCobwebs(var0.getPlayer())) {
               var0.setCanceled(true);
               if (var0.getPlayer() != null) {
                  var0.getPlayer().displayClientMessage(Component.literal("§eПаутину на заводе срезают только ножницами."), true);
               }
            }
         } else if (var0.getLevel() instanceof Level var2 && var2.getBlockState(var1).is((net.minecraft.world.level.block.Block)FLPVBlocks.MAIN_TENT.get())) {
            var0.setCanceled(true);
         } else if (var0.getLevel() instanceof Level var4 && FLPVBuild.isStructureCollisionPosition(var4, var1)) {
            var0.setCanceled(true);
         } else if (!FLPVHousing.buildAllowed(var0.getPlayer(), var0.getLevel(), var1)) {
            if (isProtectedBlock(var1)) {
               if (canBypassProtection(var0.getPlayer())) {
                  return;
               }

               var0.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onBlockPlace(EntityPlaceEvent var0) {
      BlockPos var1 = var0.getPos();
      if (!FLPVFactoryScaffolds.placeAllowed(var0)) {
         if (!FLPVHousing.buildAllowed(var0.getEntity(), var0.getLevel(), var1)) {
            if (isProtectedBlock(var1)) {
               if (canBypassProtection(var0.getEntity())) {
                  return;
               }

               if (WeedAdventure.isJobBlock(var0.getPlacedBlock()) && !isInAnyBase(var1.getX(), var1.getZ())) {
                  return;
               }

               if (SirenAdventure.placeAllowed(var0)) {
                  return;
               }

               var0.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onExplosionDetonate(Detonate var0) {
      Level var1 = var0.getLevel();
      if (!var1.isClientSide && !var0.getAffectedBlocks().isEmpty()) {
         String var2 = var1.dimension().location().toString();
         List var3 = FLPVIndustry.zonesOf(var2);
         if (!FLPVDroneBlast.breaksEverywhere(var0.getExplosion())) {
            var0.getAffectedBlocks()
               .removeIf(
                  var3x -> !FLPVIndustry.blastBreaks(var3, var2, var3x)
                     || var1.getBlockState(var3x).is((net.minecraft.world.level.block.Block)FLPVBlocks.MAIN_TENT.get())
               );
         }

         boolean var4 = FLPVDroneBlast.breaksEverywhere(var0.getExplosion());
         if (var4) {
            EVERYWHERE_BREAK = true;
         }

         try {
            HashSet<BlockPos> var5 = new HashSet<>(var0.getAffectedBlocks());

            for (BlockPos var7 : var5) {
               for (Direction var11 : Direction.values()) {
                  BlockPos var12 = var7.relative(var11);
                  if (!var5.contains(var12) && var1.getChunkSource().getChunkNow(var12.getX() >> 4, var12.getZ() >> 4) != null) {
                     BlockState var13 = var1.getBlockState(var12);
                     if (!var13.isAir()
                        && (var13.getFluidState().isEmpty() || !(var13.getBlock() instanceof LiquidBlock))
                        && (var13.getBlock() instanceof FallingBlock || !var13.isCollisionShapeFullBlock(var1, var12))) {
                        FLPVMapRollback.remember(var1, var12, var13);
                     }
                  }
               }
            }

            for (BlockPos var18 : new ArrayList<>(var0.getAffectedBlocks())) {
               BlockState var19 = var1.getBlockState(var18);
               if (!var19.isAir()) {
                  FLPVMapRollback.remember(var1, var18, var19);
                  var1.destroyBlock(var18, false);
               }
            }
         } finally {
            EVERYWHERE_BREAK = false;
         }

         var0.getAffectedBlocks().clear();
      } else {
         var0.getAffectedBlocks().clear();
      }
   }

   @SubscribeEvent
   public static void onBucketUse(FillBucketEvent var0) {
      if (var0.getTarget() instanceof BlockHitResult var2) {
         BlockPos var3 = var2.getBlockPos();
         BlockPos var4 = var3.relative(var2.getDirection());
         if (FLPVHousing.buildAllowed(var0.getEntity(), var0.getLevel(), var3) && FLPVHousing.buildAllowed(var0.getEntity(), var0.getLevel(), var4)) {
            return;
         }

         if (isProtectedBlock(var3) || isProtectedBlock(var4)) {
            if (canBypassProtection(var0.getEntity())) {
               return;
            }

            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock var0) {
      Player var2 = var0.getEntity();
      if (var2 != null && isPlayerKnocked(var2.getUUID())) {
         var0.setCanceled(true);
      } else {
         if (var2 instanceof ServerPlayer var3 && !var3.isSpectator()) {
            Vec3 var4 = var3.getEyePosition();
            Vec3 var5 = var3.getViewVector(1.0F);
            Vec3 var6 = var4.add(var5.scale(4.5));
            AABB var7 = var3.getBoundingBox().inflate(5.0);

            for (Entity var9 : var3.serverLevel()
               .getEntities(
                  var3,
                  var7,
                  var0x -> var0x instanceof RagdollEntity
                     || var0x != null && (var0x.getClass().getName().contains("CorpseEntity") || var0x.getClass().getName().contains("corpse"))
               )) {
               if (var9 instanceof RagdollEntity var10 && var10.isCorpse()) {
                  if (var10.getBoundingBox().inflate(1.5).clip(var4, var6).isPresent() || var10.position().distanceToSqr(Vec3.atCenterOf(var0.getPos())) <= 4.0) {
                     var10.openLootMenu(var3);
                     var0.setCanceled(true);
                     var0.setCancellationResult(InteractionResult.SUCCESS);
                     return;
                  }
               } else if (var9 != null
                  && (var9.getClass().getName().contains("CorpseEntity") || var9.getClass().getName().contains("corpse"))
                  && (
                     var9.getBoundingBox().inflate(1.5).clip(var4, var6).isPresent()
                        || var9.position().distanceToSqr(Vec3.atCenterOf(var0.getPos())) <= 4.0
                        || var9.position().distanceToSqr(var4) <= 16.0
                  )) {
                  Container var11 = null;
                  if (var9 instanceof CorpseEntity var12) {
                     var11 = var12.getInventory();
                  } else {
                     try {
                        Method var13 = var9.getClass().getMethod("getInventory");
                        if (var13.invoke(var9) instanceof Container var15) {
                           var11 = var15;
                        }
                     } catch (Throwable var16) {
                     }
                  }

                  if (var11 != null) {
                     String var30 = var9.getDisplayName().getString();
                     String var32 = var30 != null && !var30.isBlank() ? var30 : "Труп";
                     Container var34 = var11;
                     NetworkHooks.openScreen(
                        var3,
                        new SimpleMenuProvider((var2x, var3x, var4x) -> new ReforgerInventoryMenu(var2x, var3x, var34, var9), Component.literal(var32)),
                        var3x -> {
                           var3x.writeInt(var9.getId());
                           var3x.writeInt(var34.getContainerSize());
                           var3x.writeUtf(var32);
                        }
                     );
                     var0.setCanceled(true);
                     var0.setCancellationResult(InteractionResult.SUCCESS);
                     return;
                  }
               }
            }

            BlockState var24 = var0.getLevel().getBlockState(var0.getPos());
            if (var24.is((net.minecraft.world.level.block.Block)FLPVBlocks.BUILD_COLLISION.get())) {
               FLPVBuild.PlacedStructureState var26 = FLPVBuild.findPlacedByCollisionPos(var0.getPos());
               if (var26 == null) {
                  var26 = FLPVBuild.findNearestAmmoDepot(var0.getLevel(), Vec3.atCenterOf(var0.getPos()), 4.0);
               }

               if (var26 != null && var26.structure == FLPVStructures.AMMO && var26.complete()) {
                  var0.setCanceled(true);
                  if (var3.isShiftKeyDown() && FLPVPvdPosts.load(var3, var26)) {
                     return;
                  }

                  FLPVAmmoSupply.openAmmoDepotMenu(var3, var26);
                  return;
               }
            }
         }

         if (var2 instanceof ServerPlayer var17) {
            ItemStack var19 = var0.getItemStack();
            if (!var19.isEmpty() && !canBypassProtection(var17)) {
               ResourceLocation var21 = ForgeRegistries.ITEMS.getKey(var19.getItem());
               if (var21 != null) {
                  String var22 = var21.getNamespace();
                  if ("mts".equals(var22)
                     || "explosives".equals(var22)
                     || "flpv".equals(var22)
                     || "qmp_s".equals(var22)
                     || "qmp_d".equals(var22)
                     || "maxstuff".equals(var22)
                     || "mtsofficialpack".equals(var22)) {
                     var0.setUseItem(Result.ALLOW);
                  }

                  if (!var17.hasPermissions(2) && "mts".equals(var22)) {
                     String var23 = var21.getPath();
                     if (var23.contains("_v.") || var23.startsWith("v.") || var23.contains("vehicle")) {
                        int var25 = var23.indexOf(46);
                        String var27 = var25 != -1 ? var23.substring(var25 + 1) : var23;
                        int var28 = FLPVLevels.getRequiredRankForVehicle(var27);
                        int var29 = FLPVLevels.getLevel(var17.getUUID());
                        int var31 = FLPVLevels.getRankIndex(var29);
                        if (var31 < var28) {
                           var0.setCanceled(true);
                           String var33 = FLPVLevels.getRankNameForIndex(var28);
                           var17.sendSystemMessage(Component.literal("§cУ вас недостаточное звание для размещения этой техники! Требуется: §e" + var33));
                           return;
                        }
                     }
                  }
               }
            }
         }

         if (!canBypassProtection(var2)) {
            BlockPos var18 = var0.getPos();
            ItemStack var20 = var0.getItemStack();
            if (!var20.isEmpty() && isProtectedBlock(var18)) {
               Item var1 = var20.getItem();
               if (var1 == Items.FLINT_AND_STEEL || var1 == Items.FIRE_CHARGE || var1 instanceof HoeItem || var1 instanceof ShovelItem) {
                  var0.setCanceled(true);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEntityMount(EntityMountEvent var0) {
      if (var0.isMounting() && var0.getEntityMounting() instanceof ServerPlayer) {
         ServerPlayer var1 = (ServerPlayer)var0.getEntityMounting();
         if (var1.hasPermissions(2)) {
            return;
         }

         Entity var2 = var0.getEntityBeingMounted();
         if (var2 != null && var2.getClass().getName().equals("mcinterface1201.BuilderEntityLinkedSeat")) {
            try {
               BuilderEntityLinkedSeat var3 = (BuilderEntityLinkedSeat)var2;
               if (var3.entity instanceof PartSeat var4 && var4.placementDefinition.isController) {
                  EntityVehicleF_Physics var5 = var4.vehicleOn;
                  if (var5 != null) {
                     String var6 = ((JSONVehicle)var5.definition).systemName;
                     int var7 = FLPVLevels.getRequiredRankForVehicle(var6);
                     int var8 = FLPVLevels.getLevel(var1.getUUID());
                     int var9 = FLPVLevels.getRankIndex(var8);
                     if (var9 < var7) {
                        var0.setCanceled(true);
                        String var10 = FLPVLevels.getRankNameForIndex(var7);
                        var1.sendSystemMessage(Component.literal("§cУ вас недостаточное звание для управления этой техникой! Требуется: §e" + var10));
                     }
                  }
               }
            } catch (Throwable var11) {
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPistonPre(net.minecraftforge.event.level.PistonEvent.Pre var0) {
      PistonStructureResolver var1 = var0.getStructureHelper();
      if (var1 != null) {
         for (BlockPos var3 : var1.getToPush()) {
            if (isProtectedBlock(var3)) {
               var0.setCanceled(true);
               return;
            }

            BlockPos var4 = var3.relative(var0.getDirection());
            if (isProtectedBlock(var4)) {
               var0.setCanceled(true);
               return;
            }
         }

         for (BlockPos var6 : var1.getToDestroy()) {
            if (isProtectedBlock(var6)) {
               var0.setCanceled(true);
               return;
            }
         }
      }
   }

   public static boolean shouldCancelBlockBreak(BlockPos var0, Entity var1) {
      return canBypassProtection(var1) ? false : isProtectedBlock(var0);
   }

   public static boolean shouldCancelBlockBreak(Level var0, BlockPos var1, Entity var2) {
      return !EVERYWHERE_BREAK && !canBypassProtection(var2) ? !FLPVIndustry.blastBreaks(var0, var1) : false;
   }

   @SubscribeEvent
   public static void onCommand(CommandEvent var0) {
      try {
         CommandSourceStack var2 = (CommandSourceStack)var0.getParseResults().getContext().getSource();
         Entity var3 = var2.getEntity();
         ServerPlayer var1;
         if (var3 instanceof ServerPlayer && !FLPVAuthStorage.isAuthenticated((var1 = (ServerPlayer)var3).getUUID())) {
            var0.setCanceled(true);
            var1.sendSystemMessage(Component.literal("§cВы должны авторизоваться перед вводом команд!"));
         }
      } catch (Exception var4) {
      }
   }

   @SubscribeEvent
   public static void onPlayerInteract(PlayerInteractEvent var0) {
      Player var2 = var0.getEntity();
      ServerPlayer var1;
      if (var2 instanceof ServerPlayer && !FLPVAuthStorage.isAuthenticated((var1 = (ServerPlayer)var2).getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLivingAttack(LivingAttackEvent var0) {
      Entity var2 = var0.getSource().getEntity();
      ServerPlayer var1;
      if (var2 instanceof ServerPlayer && !FLPVAuthStorage.isAuthenticated((var1 = (ServerPlayer)var2).getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onTabListNameFormat(TabListNameFormat var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         FLPVTeam var6 = FLPVTeams.teamOf(var1);
         int var3 = FLPVLevels.getRankXp(var1.getUUID());
         MutableComponent var4 = Component.empty();
         if (var1.hasPermissions(2)) {
            var4.append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
               .append(Component.literal("Admin").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD}))
               .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
         }

         if (!var1.hasPermissions(2) && FLPVMedia.isMedia(var1)) {
            var4.append(FLPVMedia.tabPrefix());
         }

         if (var6 == FLPVTeam.BLUE) {
            var4.append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
               .append(Component.literal("Синие").withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.BOLD}))
               .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
         } else if (var6 == FLPVTeam.RED) {
            var4.append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
               .append(Component.literal("Красные").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}))
               .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
         }

         String var5 = FLPVLevels.getRankShortName(var3);
         var4.append(Component.literal(var5).withStyle(ChatFormatting.GRAY)).append(Component.literal(" "));
         var4.append(Component.literal(var1.getGameProfile().getName()).withStyle(ChatFormatting.WHITE));
         var0.setDisplayName(var4);
      }
   }

   private static int addVehicleMaintenanceCommand(CommandSourceStack var0, String var1, int var2, String var3, int var4) {
      if (var0.getEntity() instanceof ServerPlayer var5) {
         if (!var5.hasPermissions(2)) {
            var0.sendFailure(Component.literal("§cУ вас нет прав администратора."));
            return 0;
         } else {
            String var22 = var1.toLowerCase(Locale.ROOT);
            if (!var22.equals("red") && !var22.equals("blue")) {
               var0.sendFailure(Component.literal("§cУкажите корректную сторону: red или blue."));
               return 0;
            } else {
               EntityVehicleF_Physics var7 = getLookedAtVehicle(var5, 10.0);
               if (var7 == null) {
                  var0.sendFailure(Component.literal("§cВы должны смотреть на технику вплотную."));
                  return 0;
               } else {
                  String var8 = ((JSONVehicle)var7.definition).packID + ":" + ((JSONVehicle)var7.definition).systemName;
                  String var9 = var7.subDefinition != null && var7.subDefinition.subName != null ? var7.subDefinition.subName : "";
                  if (FLPVVehicleTerminalManager.isRegistered(var22, var8, var9)) {
                     var0.sendFailure(Component.literal("§cЭта техника уже зарегистрирована для стороны " + var22 + "!"));
                     return 0;
                  } else {
                     String var10 = ((JSONVehicle)var7.definition).systemName;

                     try {
                        if ((Object)PackParser.getItem(((JSONVehicle)var7.definition).packID, ((JSONVehicle)var7.definition).systemName, var9) instanceof ItemVehicle var12
                           )
                         {
                           String var13 = var12.getItemName();
                           if (var13 != null && !var13.isBlank()) {
                              var10 = var13;
                           } else if (var12.subDefinition != null && var12.subDefinition.name != null && !var12.subDefinition.name.isBlank()) {
                              var10 = var12.subDefinition.name;
                           }
                        }
                     } catch (Throwable var21) {
                     }

                     int var23 = FLPVVehicleTerminalManager.getNextFreeId(var22);
                     String var24 = ((JSONVehicle)var7.definition).systemName.toLowerCase(Locale.ROOT);
                     boolean var25 = var24.contains("mi24")
                        || var24.contains("su25")
                        || var24.contains("heli")
                        || var24.contains("plane")
                        || var24.contains("ka50")
                        || var24.contains("mi8")
                        || var24.contains("mig")
                        || var24.contains("air")
                        || var24.contains("pylon");
                     String var14 = var25 ? "AIR" : "LAND";
                     int var15 = FLPVVehicleTerminalManager.parseRank(var3);

                     String var16 = switch (var15) {
                        case 1 -> "Corporal";
                        case 2 -> "Sergeant";
                        case 3 -> "Lieutenant";
                        case 4 -> "Captain";
                        case 5 -> "Major";
                        default -> "Private";
                     };
                     String var17 = null;

                     try {
                        IWrapperNBT var18 = InterfaceManager.coreInterface.getNewNBTWrapper();
                        var7.save(var18);
                        CompoundTag var19 = MtsVehicleSpawnCompat.getCompoundTagFromNBT(var18);
                        if (var19 != null) {
                           var19.remove("uniqueUUID");
                           var19.remove("UUID");
                           var17 = var19.toString();
                        }
                     } catch (Throwable var20) {
                        LogManager.getLogger("flpv").warn("Failed to serialize vehicle NBT on maintenance add", var20);
                     }

                     FLPVVehicleTerminalManager.VehicleConfig var26 = new FLPVVehicleTerminalManager.VehicleConfig(
                        var23, var22, var8, var9, var10, var16, var2, var4 * 20, true, var14, 3, var17
                     );
                     FLPVVehicleTerminalManager.addVehicle(var26);
                     String var27 = var10;
                     var0.sendSuccess(
                        () -> Component.literal("§aТехника [" + var27 + "] успешно зарегистрирована для стороны " + var22 + " под ID: [" + var23 + "]"), true
                     );
                     return 1;
                  }
               }
            }
         }
      } else {
         var0.sendFailure(Component.literal("§cЭту команду может выполнять только игрок."));
         return 0;
      }
   }

   private static int removeVehicleMaintenanceCommand(CommandSourceStack var0, String var1, int var2) {
      if (var0.getEntity() instanceof ServerPlayer var3) {
         if (!var3.hasPermissions(2)) {
            var0.sendFailure(Component.literal("§cУ вас нет прав администратора."));
            return 0;
         } else {
            String var6 = var1.toLowerCase(Locale.ROOT);
            if (!var6.equals("red") && !var6.equals("blue")) {
               var0.sendFailure(Component.literal("§cУкажите корректную сторону: red или blue."));
               return 0;
            } else {
               boolean var5 = FLPVVehicleTerminalManager.removeVehicle(var6, var2);
               if (var5) {
                  var0.sendSuccess(() -> Component.literal("§aЗапись под ID [" + var2 + "] успешно удалена для стороны " + var6), true);
                  return 1;
               } else {
                  var0.sendFailure(Component.literal("§cЗапись под ID [" + var2 + "] не найдена для стороны " + var6));
                  return 0;
               }
            }
         }
      } else {
         var0.sendFailure(Component.literal("§cЭту команду может выполнять только игрок."));
         return 0;
      }
   }

   private static int listVehiclesMaintenanceCommand(CommandSourceStack var0, String var1) {
      String var2 = var1.toLowerCase(Locale.ROOT);
      if (!var2.equals("red") && !var2.equals("blue")) {
         var0.sendFailure(Component.literal("§cУкажите корректную сторону: red или blue."));
         return 0;
      } else {
         ArrayList<FLPVVehicleTerminalManager.VehicleConfig> var3 = new ArrayList<>();

         for (FLPVVehicleTerminalManager.VehicleConfig var5 : FLPVVehicleTerminalManager.getConfiguredVehicles()) {
            if (var5.side != null && var5.side.equalsIgnoreCase(var2)) {
               var3.add(var5);
            }
         }

         if (var3.isEmpty()) {
            var0.sendSuccess(() -> Component.literal("§7Список техники для стороны " + var2 + " пуст."), false);
            return 0;
         } else {
            var0.sendSuccess(() -> Component.literal("§e=== Список техники для стороны " + var2.toUpperCase(Locale.ROOT) + " ==="), false);

            for (FLPVVehicleTerminalManager.VehicleConfig var7 : var3) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§f["
                        + var7.id
                        + "] "
                        + var7.displayName
                        + "\n§7Supplies: "
                        + var7.spawnCostMS
                        + "\n§7Rank: "
                        + var7.minRank
                        + "\n§7Cooldown: "
                        + var7.cooldownTicks / 20
                        + " сек\n"
                  ),
                  false
               );
            }

            return var3.size();
         }
      }
   }

   public static EntityVehicleF_Physics getLookedAtVehicle(ServerPlayer var0, double var1) {
      Vec3 var3 = var0.getEyePosition(1.0F);
      Vec3 var4 = var0.getViewVector(1.0F).normalize();
      EntityVehicleF_Physics var5 = null;
      double var6 = Double.MAX_VALUE;
      WrapperWorld var8 = WrapperWorld.getWrapperFor(var0.level());

      for (EntityVehicleF_Physics var10 : var8.getEntitiesOfType(EntityVehicleF_Physics.class)) {
         double var11 = var10.position.x;
         double var13 = var10.position.y;
         double var15 = var10.position.z;
         double var17 = var11 - var3.x;
         double var19 = var13 - var3.y;
         double var21 = var15 - var3.z;
         double var23 = var17 * var4.x + var19 * var4.y + var21 * var4.z;
         if (var23 > 0.0 && var23 <= var1) {
            double var25 = var3.x + var23 * var4.x;
            double var27 = var3.y + var23 * var4.y;
            double var29 = var3.z + var23 * var4.z;
            double var31 = (var11 - var25) * (var11 - var25) + (var13 - var27) * (var13 - var27) + (var15 - var29) * (var15 - var29);
            double var33 = Math.sqrt(var31);
            double var35 = 5.0;
            if (var33 <= var35 && var33 < var6) {
               var6 = var33;
               var5 = var10;
            }
         }
      }

      return var5;
   }

   public record AttackerInfo(UUID uuid, FLPVServerEvents.KillType type) {
   }

   public static class ChunkCoord {
      public final int x;
      public final int z;

      public ChunkCoord(int var1, int var2) {
         this.x = var1;
         this.z = var2;
      }

      @Override
      public boolean equals(Object var1) {
         if (this == var1) {
            return true;
         } else {
            return !(var1 instanceof FLPVServerEvents.ChunkCoord var2) ? false : this.x == var2.x && this.z == var2.z;
         }
      }

      @Override
      public int hashCode() {
         return 31 * this.x + this.z;
      }
   }

   private record DeferredBase(double x, double y, double z, double deathX, double deathY, double deathZ, long earliestTick, long latestTick) {
   }

   private record Downer(UUID by, boolean mine, boolean vehicle) {
   }

   public static enum GameState {
      NONE("Нет игры"),
      STARTING("Старт"),
      RUNNING("Идет"),
      ENDED("Окончена");

      private final String label;

      private GameState(String var3) {
         this.label = var3;
      }

      public String label() {
         return this.label;
      }
   }

   public static enum KillType {
      REGULAR,
      MINE,
      VEHICLE;
   }

   private record LockedPos(double x, double y, double z) {
   }

   public static class MapRenderTask {
      public final CommandSourceStack source;
      public final ServerLevel level;
      public final double minX;
      public final double minZ;
      public final double maxX;
      public final double maxZ;
      public final int width;
      public final int height;
      public final int[] rgbBuffer;
      public static final short NO_HEIGHT = -32768;
      public final short[] heightBuffer;
      public volatile boolean finishing;
      public final int rowsPerTick;
      public final boolean isTest;
      public final boolean isPatch;
      public final boolean[] renderedPixels;
      public final List<FLPVServerEvents.ChunkCoord> pendingChunks;
      public final Map<FLPVServerEvents.ChunkCoord, CompletableFuture<?>> activeLoads;
      public final Map<FLPVServerEvents.ChunkCoord, Integer> retryCounts = new HashMap<>();
      final Map<FLPVServerEvents.ChunkCoord, CompletableFuture<Boolean>> reads = new HashMap<>();
      final ArrayDeque<FLPVServerEvents.ChunkCoord> notOnDisk = new ArrayDeque<>();
      final MapDiskReader disk;
      public int nextChunkIndex = 0;
      public int chunksRendered = 0;
      public final int totalChunks;
      public int tickCounter = 0;

      public MapRenderTask(CommandSourceStack var1, int var2, boolean var3, boolean var4) {
         this.source = var1;
         this.level = var1.getLevel();
         this.disk = new MapDiskReader(this.level);
         this.isTest = var3;
         this.isPatch = var4;
         FLPVSettings var5 = FLPVServerData.settings();
         if (var3) {
            this.minX = var5.minX();
            this.minZ = var5.minZ();
            this.maxX = var5.minX() + 512.0;
            this.maxZ = var5.minZ() + 512.0;
            this.width = 512;
            this.height = 512;
         } else {
            double var6 = (Double)FLPVConfig.MAP_MIN_X.get();
            double var8 = (Double)FLPVConfig.MAP_MAX_X.get();
            double var10 = (Double)FLPVConfig.MAP_MIN_Z.get();
            double var12 = (Double)FLPVConfig.MAP_MAX_Z.get();
            this.minX = Math.min(var6, var8);
            this.maxX = Math.max(var6, var8);
            this.minZ = Math.min(var10, var12);
            this.maxZ = Math.max(var10, var12);
            int var14 = (int)Math.round(this.maxX - this.minX);
            int var15 = (int)Math.round(this.maxZ - this.minZ);
            this.width = Math.max(64, Math.min(8192, var14));
            this.height = Math.max(64, Math.min(8192, var15));
         }

         this.rgbBuffer = new int[this.width * this.height];
         this.heightBuffer = new short[this.width * this.height];
         Arrays.fill(this.heightBuffer, (short)-32768);
         this.renderedPixels = var4 ? new boolean[this.width * this.height] : null;
         this.rowsPerTick = var2;
         HashSet var19 = new HashSet();
         if (var4) {
            try {
               Path var21 = FMLPaths.CONFIGDIR.get().resolve("flpv");
               Path var9 = var21.resolve("map.png");
               BufferedImage var7;
               if (Files.exists(var9) && (var7 = ImageIO.read(var9.toFile())).getWidth() == this.width && var7.getHeight() == this.height) {
                  var7.getRGB(0, 0, this.width, this.height, this.rgbBuffer, 0, this.width);

                  for (int var24 = 0; var24 < this.height; var24++) {
                     for (int var11 = 0; var11 < this.width; var11++) {
                        int var27 = var11 + var24 * this.width;
                        int var13 = this.rgbBuffer[var27] & 16777215;
                        if (var13 == 0) {
                           int var30 = FLPVServerEvents.mapPixelToBlock(this.minX, this.maxX, this.width, var11);
                           int var31 = FLPVServerEvents.mapPixelToBlock(this.minZ, this.maxZ, this.height, var24);
                           int var16 = var30 >> 4;
                           int var17 = var31 >> 4;
                           var19.add(new FLPVServerEvents.ChunkCoord(var16, var17));
                        }
                     }
                  }
               }
            } catch (Exception var18) {
               FLPV.LOGGER.error("Failed to load existing map.png for patching", var18);
            }
         }

         int var20 = (int)this.minX >> 4;
         int var22 = (int)this.maxX >> 4;
         int var23 = (int)this.minZ >> 4;
         int var25 = (int)this.maxZ >> 4;
         this.pendingChunks = new ArrayList<>();

         for (int var26 = var23; var26 <= var25; var26++) {
            for (int var28 = var20; var28 <= var22; var28++) {
               FLPVServerEvents.ChunkCoord var29 = new FLPVServerEvents.ChunkCoord(var28, var26);
               if (!var4 || var19.contains(var29)) {
                  this.pendingChunks.add(var29);
               }
            }
         }

         this.totalChunks = this.pendingChunks.size();
         this.activeLoads = new HashMap<>();
      }
   }

   private record TentZone(String locationKey, String name) {
   }

   public static class TrackedVehicle {
      public final UUID id;
      public double x;
      public double y;
      public double z;
      public float yaw;
      public int categoryOrdinal;
      public int stateOrdinal;
      public String name;
      public int leaderSquadNum;
      public boolean isSideLeader;
      public List<UUID> riders;
      public FLPVTeam team;
      public String faction = "";

      public TrackedVehicle(
         UUID var1,
         double var2,
         double var4,
         double var6,
         float var8,
         int var9,
         int var10,
         String var11,
         int var12,
         boolean var13,
         List<UUID> var14,
         FLPVTeam var15
      ) {
         this.id = var1;
         this.x = var2;
         this.y = var4;
         this.z = var6;
         this.yaw = var8;
         this.categoryOrdinal = var9;
         this.stateOrdinal = var10;
         this.name = var11;
         this.leaderSquadNum = var12;
         this.isSideLeader = var13;
         this.riders = var14 != null ? new ArrayList<>(var14) : new ArrayList<>();
         this.team = var15;
      }
   }
}
