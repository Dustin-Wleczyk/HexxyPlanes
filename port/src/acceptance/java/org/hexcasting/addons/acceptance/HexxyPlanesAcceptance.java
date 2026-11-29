package org.hexcasting.addons.acceptance;

import java.util.Objects;
import at.petrak.hexcasting.common.casting.PatternRegistryManifest;
import at.petrak.hexcasting.api.mod.HexTags;
import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.EntityIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import at.petrak.hexcasting.api.misc.MediaConstants;
import at.petrak.hexcasting.api.utils.TreeList;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import at.petrak.hexcasting.common.lib.HexItems;
import com.mojang.authlib.GameProfile;
import io.github.real_septicake.hexxyplanes.Hexxyplanes;
import io.github.real_septicake.hexxyplanes.PlaneIota;
import io.github.real_septicake.hexxyplanes.PlaneTravel;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.PacketListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod("hexxyplanes_acceptance")
public final class HexxyPlanesAcceptance {
    private static final Logger LOG = LoggerFactory.getLogger(HexxyPlanesAcceptance.class);
    private static final UUID OWNER = new UUID(2, -3);
    private static final UUID COLLISION = new UUID(259, -260);
    private static final UUID OTHER = new UUID(9, 5);
    private static final BlockPos MARK = new BlockPos(7, 82, 5);
    private static final BlockPos FOCUS = new BlockPos(5, 82, 7);
    private static final long STARTING_MEDIA = 60 * MediaConstants.SHARD_UNIT;

    public HexxyPlanesAcceptance() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            var server = event.getServer();
            server.overworld().setChunkForced(0, 0, true);
            var plane = server.getLevel(PlaneTravel.WORLD);
            if (plane != null) {
                var chunk = Hexxyplanes.chunkFromUUID(OWNER);
                plane.setChunkForced(chunk.x(), chunk.z(), true);
                plane.getChunk(chunk.x(), chunk.z());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            var server = event.getServer();
            if (server.getTickCount() != 30) return;
            try {
                run(server.overworld(), FMLPaths.GAMEDIR.get());
            } catch (Throwable failure) {
                LOG.error("HEXXYPLANES ACCEPTANCE FAIL", failure);
            } finally {
                server.halt(false);
            }
        });
    }

    private static final class Probe extends ServerPlayer {
        private String message = "";

        private Probe(ServerLevel level, UUID owner, String name) {
            super(level.getServer(), level, new GameProfile(owner, name), ClientInformation.createDefault());
            var transport = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND) {
                @Override public void setListenerForServerboundHandshake(PacketListener listener) {}
            };
            new EmbeddedChannel(transport);
            connection = new ServerGamePacketListenerImpl(level.getServer(), transport,
                    this, CommonListenerCookie.createInitial(getGameProfile(), false)) {
                @Override public void send(Packet<?> packet, ChannelFutureListener listener) {}
            };
            connection.markClientLoaded();
        }

        @Override
        public void sendSystemMessage(Component value, boolean overlay) {
            message = value.getString();
        }
    }

    private static void check(boolean success, String message) {
        if (!success) throw new AssertionError(message);
    }

    @SuppressWarnings("unchecked")
    private static TreeList<Iota> cast(Probe player, String action, boolean success, Iota... args) {
        var world = player.level();
        var registry = (Registry<ActionRegistryEntry>) BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());
        var entry = registry.get(Identifier.fromNamespaceAndPath("hexxyplanes", action)).orElseThrow();
        var drawing = entry.is(HexTags.Actions.PER_WORLD_PATTERN)
                ? Objects.requireNonNull(PatternRegistryManifest.getCanonicalStrokesPerWorld(entry.key(), world.getServer().overworld()))
                : entry.value().prototype();
        var pattern = new PatternIota(drawing);
        var image = new CastingImage(TreeList.from(List.of(args)), 0, TreeList.empty(), false, false, 0, Map.of());
        var vm = new CastingVM(image, new StaffCastEnv(player, InteractionHand.MAIN_HAND));
        var resolution = vm.queueExecuteAndWrapIota(pattern, world).getResolutionType();
        check(resolution.getSuccess() == success, action + " " + resolution + ", message " + player.message);
        return vm.getImage().getStack();
    }

    private static void fund(Probe player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
        player.getInventory().setItem(10, ItemMediaHolder.withMedia(new ItemStack(HexItems.BATTERY.get()), STARTING_MEDIA, STARTING_MEDIA));
        var advancement = player.level().getServer().getAdvancements().get(Identifier.parse("hexcasting:enlightenment"));
        for (var criterion : advancement.value().criteria().keySet()) player.getAdvancements().award(advancement, criterion);
    }

    private static long media(Probe player) {
        return HexAPI.instance().findMediaHolder(player.getInventory().getItem(10)).withdrawMedia(-1, true);
    }

    private static void run(ServerLevel overworld, Path profile) throws Exception {
        var plane = overworld.getServer().getLevel(PlaneTravel.WORLD);
        check(plane != null && plane.getMinY() == 0 && plane.getHeight() == 16, "original 16-high dedicated plane level exists");
        var ownerChunk = Hexxyplanes.chunkFromUUID(OWNER);
        check(ownerChunk.x() == -3 && ownerChunk.z() == 2 && ownerChunk.equals(Hexxyplanes.chunkFromUUID(COLLISION))
                && !ownerChunk.equals(Hexxyplanes.chunkFromUUID(OTHER)), "signed remainder preserves both distinct and colliding allocations");
        var arrival = new BlockPos(ownerChunk.getMinBlockX() + 1, 1, ownerChunk.getMinBlockZ() + 1);
        var roomMarker = arrival.offset(4, 0, 4);
        var saved = profile.resolve("owner.dat");
        boolean restoring = Files.exists(saved);
        var actor = new Probe(restoring ? plane : overworld, OWNER, "HexplaneProbe");
        if (restoring) {
            actor.load(TagValueInput.create(ProblemReporter.DISCARDING, plane.registryAccess(),
                    NbtIo.readCompressed(saved, NbtAccounter.unlimitedHeap())));
            plane.addNewPlayer(actor);
        } else {
            actor.setPos(5.5, 82, 5.5);
            overworld.addNewPlayer(actor);
        }
        fund(actor);

        if (restoring) {
            check(actor.level() == plane && plane.getBlockState(roomMarker).is(Blocks.GOLD_BLOCK)
                    && plane.getBlockState(arrival.below()).is(Hexxyplanes.BARRIER_SPAWN.get()), "world restored the original interior and marked arrival");
            var chest = (ChestBlockEntity) overworld.getBlockEntity(FOCUS);
            var carried = HexAPI.instance().findIotaHolder(chest.getItem(0)).readIota();
            check(carried instanceof PlaneIota typed && typed.getOwner().equals(OWNER)
                    && typed.getOwnerName().equals("HexplaneProbe"), "native focus resolves the same plane owner");
            checkMark(actor);
            verifyOneironaut(profile, actor, overworld);
            cast(actor, "exit_reveal", true);
            check(actor.message.contains("minecraft:overworld") && actor.message.contains(MARK.toShortString()), "restored exit is revealed");
            var before = media(actor);
            cast(actor, "plane_banish", true, new EntityIota(actor));
            check(actor.level() == overworld && actor.position().equals(Vec3.atBottomCenterOf(MARK)) && media(actor) == before,
                    "saved mark returns the player to the exact world and coordinates for zero media");
        }

        var other = new Probe(overworld, OTHER, "OtherPlane");
        other.setPos(6.5, 82, 5.5);
        overworld.addNewPlayer(other);
        fund(other);
        var own = (PlaneIota) cast(actor, "get_plane", true).getLast();
        var foreign = (PlaneIota) cast(other, "get_plane", true).getLast();
        check(own.getOwner().equals(OWNER) && !own.equals(foreign) && !own.equals(new PlaneIota(COLLISION, "Collision")),
                "plane equality uses owner value independently of the allocated chunk");
        check(cast(actor, "plane_pos", true, own).sameElements(List.of(new Vec3Iota(Vec3.atLowerCornerOf(arrival)))),
                "registered position resolves original signed allocation");
        cast(actor, "plane_banish", false, new EntityIota(actor));

        var beforeMark = media(actor);
        cast(actor, "plane_exit", true, new Vec3Iota(Vec3.atBottomCenterOf(MARK)));
        checkMark(actor);
        verifyOneironaut(profile, actor, overworld);
        check(media(actor) == beforeMark - 3 * MediaConstants.SHARD_UNIT, "mark charges the original three shards");
        cast(actor, "exit_reveal", true);
        check(actor.message.contains("minecraft:overworld") && actor.message.contains(MARK.toShortString()),
                "registered reveal sends the marked dimension and coordinates");

        if (!restoring) {
            var focus = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(focus).writeIota(own, false), "native focus writes PlaneIota");
            var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), overworld.registryAccess());
            try {
                ItemStack.STREAM_CODEC.encode(bytes, focus);
                var decoded = HexAPI.instance().findIotaHolder(ItemStack.STREAM_CODEC.decode(bytes)).readIota();
                check(own.equals(decoded), "native focus stream preserves owner");
            } finally {
                bytes.release();
            }
            overworld.setBlockAndUpdate(FOCUS, Blocks.CHEST.defaultBlockState());
            ((ChestBlockEntity) overworld.getBlockEntity(FOCUS)).setItem(0, focus);
        }

        var beforeEntry = media(actor);
        cast(actor, "enter_plane", true, own, new EntityIota(actor));
        check(actor.level() == plane && actor.position().equals(Vec3.atBottomCenterOf(arrival))
                && media(actor) == beforeEntry - 10 * MediaConstants.SHARD_UNIT, "player enters actual personal world with original entry price");
        var ambit = new CastingVM(new CastingImage(), new StaffCastEnv(actor, InteractionHand.MAIN_HAND)).getEnv();
        check(ambit.isVecInAmbit(Vec3.atCenterOf(roomMarker))
                && !ambit.isVecInAmbit(new Vec3(ownerChunk.getMinBlockX() + 16, 1, arrival.getZ())),
                "plane ambit excludes adjacent plane coordinates");
        cast(actor, "plane_exit", false, new Vec3Iota(Vec3.atBottomCenterOf(arrival)));
        checkMark(actor);
        plane.setBlockAndUpdate(roomMarker, Blocks.GOLD_BLOCK.defaultBlockState());

        var pig = EntityTypes.PIG.create(plane, EntitySpawnReason.COMMAND);
        pig.setPos(Vec3.atBottomCenterOf(arrival.offset(4, 0, 2)));
        check(plane.addFreshEntity(pig), "actual pig spawns inside the plane");
        var pigId = pig.getUUID();
        var beforeBanish = media(actor);
        cast(actor, "plane_banish", true, new EntityIota(pig));
        var returnedPig = overworld.getEntity(pigId);
        check(returnedPig != null && returnedPig.position().equals(Vec3.atLowerCornerOf(MARK))
                && media(actor) == beforeBanish - 5 * MediaConstants.SHARD_UNIT, "actual banished pig uses caster mark and original price");
        returnedPig.discard();

        overworld.setBlockAndUpdate(MARK, Blocks.STONE.defaultBlockState());
        cast(actor, "plane_banish", false, new EntityIota(actor));
        check(actor.level() == plane && actor.position().equals(Vec3.atBottomCenterOf(arrival)), "blocked return leaves player and mark in place");
        checkMark(actor);
        overworld.removeBlock(MARK, false);

        var barrierPos = arrival.below();
        actor.setShiftKeyDown(true);
        actor.setPose(Pose.CROUCHING);
        plane.getBlockState(barrierPos).attack(plane, barrierPos, actor);
        check(actor.level() == plane, "sneaking wall attack keeps player in the plane");
        actor.setShiftKeyDown(false);
        actor.setPose(Pose.STANDING);
        plane.getBlockState(barrierPos).attack(plane, barrierPos, actor);
        check(actor.level() == overworld && actor.position().equals(Vec3.atBottomCenterOf(MARK)), "barrier attack exits to the explicit mark");

        fund(actor);
        if (restoring) {
            cast(actor, "plane_exit", true, new NullIota());
            check(PlaneTravel.mark(actor) == null, "registered Null mark clears the native attachment");
        } else {
            cast(actor, "enter_plane", true, own, new EntityIota(actor));
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, plane.registryAccess());
            actor.saveWithoutId(output);
            NbtIo.writeCompressed(output.buildResult(), saved);
        }
        LOG.info(restoring ? "HEXXYPLANES RESTART PASS" : "HEXXYPLANES CAPTURE PASS");
        Files.writeString(profile.resolve("acceptance-result.txt"), "PASS " + Files.readString(profile.resolve("expected-token.txt")));
    }

    @SuppressWarnings("unchecked")
    private static void verifyOneironaut(Path profile, Probe actor, ServerLevel overworld) {
        boolean paired = profile.getFileName().toString().contains("oneironaut");
        check(ModList.get().isLoaded("oneironaut") == paired, "actual fixture provider set");
        var registry = (Registry<ActionRegistryEntry>) BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());
        var action = registry.getValue(Identifier.parse("hexxyplanes:exit_deconstruct"));
        check((action != null) == paired, "original optional pattern follows provider presence");
        if (paired) {
            var result = cast(actor, "exit_deconstruct", true);
            check(result.size() == 2 && result.get(0) instanceof net.beholderface.oneironaut.casting.iotatypes.DimIota dimension
                    && dimension.toWorld(overworld.getServer()) == overworld
                    && result.get(1).equals(new Vec3Iota(Vec3.atBottomCenterOf(MARK))),
                    "adapter resolves the actual Oneironaut DimIota and exact marked position");
            var world = actor.level();
            var provider = registry.getValue(Identifier.parse("oneironaut:getdimheight"));
            var vm = new CastingVM(new CastingImage(TreeList.from(List.of(result.get(0))), 0, TreeList.empty(),
                    false, false, 0, Map.of()), new StaffCastEnv(actor, InteractionHand.MAIN_HAND));
            check(vm.queueExecuteAndWrapIota(new PatternIota(provider.prototype()), world).getResolutionType().getSuccess()
                    && vm.getImage().getStack().size() == 2, "registered Oneironaut action consumes the returned dimension");
        }
    }

    private static void checkMark(Probe actor) {
        var mark = PlaneTravel.mark(actor);
        check(mark != null && mark.getDimension().equals(Level.OVERWORLD) && mark.getPosition().equals(MARK), "exact native player exit mark");
    }
}
