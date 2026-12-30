package com.doomstory;

import com.doomstory.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.doomstory.Director.*;

/** The six scenes of the script. Times are in ticks (20 = 1 second). */
public class Scenes {
    /** Schedules a scene and returns its end time. */
    static int load(int scene) {
        return switch (scene) {
            case 1 -> hook();
            case 2 -> meeting();
            case 3 -> job();
            case 4 -> cakeWait();
            case 5 -> fight();
            default -> ending();
        };
    }

    // ================================================================ 1. Hook
    private static int hook() {
        giveDirt(player);
        int t = 20;
        at(1, () -> shot(P(10, 4, 25), P(8.5, 3.5, 19), P(8, 4, 9), P(8, 3, 11), 20 + Timing.ticks(1, 1)));
        t = talk(t, 1, 1) + 2;

        final int boom = t;
        at(boom - 8, () -> shot(P(-5, 8, 28), P(-6, 9, 30), P(8, 5, 7), P(8, 9, 7), 40));
        at(boom, () -> removeRoof(true));
        t += 35;
        onMe(t, Timing.ticks(1, 2));
        t = talk(t, 1, 2);

        final int sky = t;
        at(sky, () -> {
            greenSky(40);
            nightVision();
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, P(8, 8, 6), 4f, 0.7f);
            still(P(8, 2, 22), P(8, 14, 5), 70);
        });
        for (int i = 1; i <= 40; i++) {
            final int step = i;
            at(sky + i, () -> time(6000 + 300L * step));
        }
        t += 40;

        // The portal opens above the roofless house
        final int gate = t;
        openPortal(gate, P(8.5, 14.5, 4.5), 3, 130);
        t += 30;

        final int down = t;
        at(down, () -> {
            spawnDoom(P(8.5, 13, 4.5), 0f, DoomVillain.FLY);
            move(doom, P(8, 1, 6.5), 100, 0, false);
            shot(P(13, 6, 24), P(10, 12, 17), P(8.5, 14, 4.5), P(8, 2.5, 6.5), 100);
        });
        for (int i = 2; i < 100; i += 2) {
            at(down + i, () -> particles(GREEN, doom.position().add(0, 1, 0), 10, 0.3, 0));
        }
        t += 101;
        at(t, () -> {
            doom.setAnim(DoomVillain.LAND);
            sound(SoundEvents.GENERIC_EXPLODE, P(8, 1, 6.5), 0.8f, 1.6f);
            particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, P(8, 1.1, 6.5), 30, 0.8, 0.02);
        });
        t += 12;

        at(t, () -> {
            doom.setAnim(DoomVillain.LAUGH);
            shot(P(8.6, 2.6, 9.6), P(8.2, 2.7, 8.8), P(8, 2.8, 6.5), P(8, 2.9, 6.5), Timing.ticks(1, 3));
        });
        t = talk(t, 1, 3);
        at(t, () -> {
            doom.setAnim(DoomVillain.IDLE);
        });
        onMe(t, Timing.ticks(1, 4));
        return talk(t, 1, 4) + 15;
    }

    // ================================================================ 2. First meeting
    private static int meeting() {
        removeRoof(false);
        greenSky(1);
        spawnDoom(P(8, 1, 4.5), 0f, DoomVillain.IDLE);
        face(doom, player.position());
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchantments.SHARPNESS, 5);
        giveItem(sword);

        Vec3 doomShot = P(9.0, 2.8, 7.2), doomLook = P(8, 2.8, 4.5);
        Vec3 wide = P(12.3, 4.5, 9.3), wideLook = P(7.5, 2, 6);

        int t = 10;
        at(t, () -> { doom.setAnim(DoomVillain.TALK); shot(doomShot, P(8.7, 2.8, 6.8), doomLook, doomLook, 70); });
        t = talk(t, 2, 1);
        at(t, () -> doom.setAnim(DoomVillain.IDLE));
        onMe(t, 80);
        t = talk(t, 2, 2);
        at(t, () -> { doom.setAnim(DoomVillain.TALK); still(doomShot, doomLook, 60); });
        t = talk(t, 2, 3);
        at(t, () -> { doom.setAnim(DoomVillain.IDLE); still(wide, wideLook, 60); });
        t = talk(t, 2, 4);

        at(t, () -> {
            doom.setAnim(DoomVillain.POINT);
            sound(SoundEvents.EVOKER_CAST_SPELL, doom.position(), 2f, 1f);
            shot(P(11, 2.6, 6.5), P(10.4, 2.5, 6.5), P(8, 2.3, 6.5), P(8, 2.3, 7), 50);
        });
        for (int i = 8; i < 32; i += 2) {
            final double f = (i - 8) / 24.0;
            at(t + i, () -> particles(ParticleTypes.WITCH, P(7.6, 2.4, 5.2).lerp(player.position().add(0, 1.2, 0), f), 6, 0.08, 0));
        }
        t += 34;
        at(t, () -> {
            ItemStack carrot = new ItemStack(Items.CARROT);
            carrot.setHoverName(Component.literal("Gajar (Vitamin A)"));
            giveItem(carrot);
            sound(SoundEvents.ITEM_PICKUP, player.position(), 2f, 0.6f);
            particles(ParticleTypes.HAPPY_VILLAGER, player.position().add(0, 1.2, 0), 25, 0.3, 0);
        });
        onMe(t, 60);
        t = talk(t + 10, 2, 5);
        at(t, () -> { doom.setAnim(DoomVillain.TALK); still(doomShot, doomLook, 50); });
        return talk(t, 2, 6) + 15;
    }

    // ================================================================ 3. The job
    private static int job() {
        removeRoof(false);
        greenSky(1);
        spawnDoom(P(8, 1, 4.5), 0f, DoomVillain.IDLE);
        face(doom, player.position());

        // Doom pulls Aap into a portal
        at(1, () -> still(P(4.5, 3.5, 9.5), P(9.5, 2.3, 6), 80));
        at(20, () -> {
            doom.setAnim(DoomVillain.POINT);
            sound(SoundEvents.EVOKER_CAST_SPELL, doom.position(), 2f, 0.8f);
        });
        openPortal(30, P(11.5, 3.0, 6.5), 2, 60);
        at(50, () -> walkPlayer(player.position(), P(11.3, 1.8, 6.9), 30, 250f));
        for (int i = 50; i < 82; i += 2) at(i, () -> particles(GREEN, player.position().add(0, 1, 0), 20, 0.4, 0));

        // Out on the other side, far away at Doom's castle
        at(84, () -> {
            Net.flash(player, 70);
            doom.discard();
            movePlayer(C(22.5, 0, 16.5), 180f);
            spawnDoom(C(19.5, 0, 9.5), 0f, DoomVillain.IDLE);
        });
        at(140, () -> shot(C(34, 12, 34), C(28, 7, 26), C(16, 2, 10), C(21, 1, 14), 80));
        openPortal(150, C(19.5, 2.0, 9.5), 2, 60);
        at(170, () -> {
            doom.setAnim(DoomVillain.WALK);
            move(doom, C(19.5, 0, 12), 30, 0, false);
        });
        at(202, () -> {
            doom.setAnim(DoomVillain.IDLE);
            face(doom, C(22.5, 0, 16.5));
            cage(true);
            sound(SoundEvents.ANVIL_LAND, C(22.5, 0, 16.5), 1f, 0.8f);
        });

        Vec3 doomShot = C(21.8, 2.2, 14.2), doomLook = C(19.5, 1.8, 12);
        Vec3 aapShot = C(19.8, 2.2, 13.5), aapLook = C(22.5, 1.3, 16.5);

        int t = 222;
        at(t, () -> { doom.setAnim(DoomVillain.TALK); still(doomShot, doomLook, 70); });
        t = talk(t, 3, 1);
        at(t, () -> { doom.setAnim(DoomVillain.IDLE); still(aapShot, aapLook, 50); });
        t = talk(t, 3, 2);
        at(t, () -> { doom.setAnim(DoomVillain.TALK); still(doomShot, doomLook, 50); });
        t = talk(t, 3, 3);
        at(t, () -> { doom.setAnim(DoomVillain.IDLE); still(aapShot, aapLook, 50); });
        t = talk(t, 3, 4) + 10;

        // Your turn: the cage opens and the script waits for /doom done
        at(t, () -> {
            cage(false);
            markStatueArea();
            waitFor(3, "Peele nishan ke andar statue banao (chehra SOUTH ki taraf). Ban jaye to: /doom done");
        });
        return t + 20;
    }

    /** Scene 3, second half: started by /doom done once your statue is built. */
    static int jobReaction() {
        removeRoof(false);
        greenSky(1);
        spawnDoom(C(19.5, 0, 12), 0f, DoomVillain.IDLE);
        face(doom, player.position());

        // Camera distances follow the size of what you built
        BlockPos[] box = House.statueBounds(level, House.data(level));
        Vec3 mid = new Vec3((box[0].getX() + box[1].getX() + 1) / 2.0,
                (box[0].getY() + box[1].getY() + 1) / 2.0, (box[0].getZ() + box[1].getZ() + 1) / 2.0);
        double size = Math.max(6, Math.max(box[1].getY() - box[0].getY() + 1, box[1].getX() - box[0].getX() + 1));
        double top = box[1].getY() + 1, front = box[1].getZ() + 1;
        Vec3 face = new Vec3(mid.x, top - size * 0.12, mid.z);

        int t = 5;
        at(t, () -> shot(mid.add(-size * 0.5, 0, size + 14), mid.add(size * 0.3, size * 0.2, size + 10),
                mid, mid, 80));
        t = 90;
        at(t, () -> {
            doom.setAnim(DoomVillain.FLY);
            move(doom, new Vec3(mid.x, Math.max(box[0].getY(), face.y - 1.5), front + 6), 30, 3, false);
        });
        at(t + 32, () -> {
            face(doom, face);
            shot(new Vec3(mid.x + 4, face.y + 1, front + 16), new Vec3(mid.x + 2, face.y, front + 11),
                    face, face, 60);
        });
        t += 80;
        at(t, () -> {
            face(doom, player.position());
            doom.setAnim(DoomVillain.ANGRY);
            Vec3 d = doom.position();
            still(d.add(-4, 2, 1), d.add(0, 1.6, 0), 60);
        });
        t = talk(t, 3, 5);
        onMe(t, 60);
        t = talk(t, 3, 6);

        final int blast = t;
        at(blast, () -> {
            face(doom, mid);
            doom.setAnim(DoomVillain.BLAST);
            sound(SoundEvents.EVOKER_PREPARE_ATTACK, doom.position(), 4f, 0.7f);
            shot(mid.add(-size - 16, size * 0.2 + 4, size + 14), mid.add(-size - 18, size * 0.3 + 4, size + 16),
                    mid.add(-8, 0, 0), mid.add(-4, 0, 0), 90);
        });
        for (int i = 10; i < 30; i++) {
            final double f = (i - 10) / 19.0;
            at(blast + i, () -> particles(ParticleTypes.FLAME, doom.position().add(0, 1.5, 0).lerp(mid, f), 40, 0.8, 0.02));
        }
        at(blast + 30, () -> {
            blowStatue();
            damageCastle(true);
        });
        t = blast + 110;

        at(t, () -> {
            move(doom, C(12, 0, 16), 1, 0, false);
            doom.setAnim(DoomVillain.IDLE);
        });
        at(t + 3, () -> {
            face(doom, C(16, 0, 26));
            doom.setAnim(DoomVillain.TALK);
            shot(C(14, 2.5, 21), C(13, 2.3, 20), C(12, 1.8, 16), C(12, 1.8, 16), 80);
        });
        t = talk(t + 3, 3, 7) + 15;

        // You calm him down with the cake promise (say it yourself)
        at(t, () -> {
            face(doom, player.position());
            doom.setAnim(DoomVillain.ANGRY);
        });
        onMe(t, 100);
        t = talk(t, 3, 8);
        final int think = t;
        at(think, () -> {
            doom.setAnim(DoomVillain.THINK);
            still(C(14, 2.5, 21), C(12, 1.8, 16), 100);
        });
        t = talk(think + 30, 3, 9) + 10;

        final int leave = t;
        openPortal(leave, C(12, 2.0, 12.5), 2, 70);
        at(leave + 15, () -> {
            doom.setAnim(DoomVillain.WALK);
            move(doom, C(12, 0, 12.5), 40, 0, true);
            still(C(16, 3, 20), C(12, 1.5, 13), 70);
        });
        at(leave + 56, () -> {
            particles(GREEN, doom.position().add(0, 1.2, 0), 80, 0.5, 0);
            doom.discard();
        });
        at(leave + 90, () -> waitFor(4,
                "Doom chala gaya. Mahal ke farsh par apna cake rakho, phir: /doom done"));
        return leave + 100;
    }

    private static void cage(boolean closed) {
        for (int x = 21; x <= 23; x++) {
            for (int z = 15; z <= 17; z++) {
                if (x == 22 && z == 16) continue;
                for (int y = 0; y <= 2; y++) {
                    temp(pos(C(x, y, z)), (closed ? Blocks.IRON_BARS : Blocks.AIR).defaultBlockState());
                }
            }
        }
    }

    /** Yellow frame on the ground around the area where the statue goes (32 x 12, up to 100 tall). */
    private static void markStatueArea() {
        BlockPos o = House.Part.STATUE.origin(House.data(level));
        for (int x = -1; x <= 32; x++) {
            for (int z = -1; z <= 12; z++) {
                if (x == -1 || x == 32 || z == -1 || z == 12) {
                    temp(o.offset(x, -1, z), Blocks.YELLOW_CONCRETE.defaultBlockState());
                }
            }
        }
    }

    // ================================================================ 4. The cake trap
    private static int cakeWait() {
        removeRoof(false);
        damageCastle(false);
        at(5, () -> waitFor(4, "Mahal ke farsh par apna cake rakho, phir: /doom done"));
        return 20;
    }

    /** Extra, not part of the story any more: the TNT and force field plan (/doom tnt). */
    static int tntPlan() {
        removeRoof(false);
        damageCastle(false);
        time(18000);
        nightVision();
        spawnDoom(C(16.5, 1, 5.5), 0f, DoomVillain.IDLE);

        onMe(5, Timing.ticks(4, 1));
        int t = talk(5, 4, 1) + 30;

        // ---- Plan A: TNT and force field
        final int a = t;
        at(a, () -> {
            move(doom, C(12.5, 0, 16), 1, 0, false);
            for (int x = 11; x <= 13; x++) temp(pos(C(x, 0, 18)), Blocks.TNT.defaultBlockState());
            shot(C(22, 5, 25), C(21, 4, 24), C(13, 1, 18), C(13, 1, 17), 90);
        });
        final List<PrimedTnt> bombs = new ArrayList<>();
        at(a + 30, () -> {
            face(doom, player.position());
            for (int x = 11; x <= 13; x++) {
                temp(pos(C(x, 0, 18)), Blocks.AIR.defaultBlockState());
                Vec3 p = C(x + 0.5, 0, 18.5);
                PrimedTnt tnt = new PrimedTnt(level, p.x, p.y, p.z, null);
                tnt.setFuse(200);
                tnt.setDeltaMovement(Vec3.ZERO);
                bombs.add(spawn(tnt, p, 0f));
            }
            sound(SoundEvents.TNT_PRIMED, C(12, 0, 18), 2f, 1f);
        });
        at(a + 50, () -> {
            doom.setAnim(DoomVillain.POINT);
            forceField(C(12.5, 0, 16));
        });
        at(a + 65, () -> {
            for (PrimedTnt tnt : bombs) {
                // Straight flight to Aap in 20 ticks (TNT keeps 98% of its speed each tick)
                Vec3 v = player.position().add(0, 0.3, 0).subtract(tnt.position()).scale(0.02 / (1 - Math.pow(0.98, 20)));
                tnt.setNoGravity(true);
                tnt.setDeltaMovement(v);
                tnt.hurtMarked = true;
            }
        });
        at(a + 85, () -> {
            bombs.forEach(Entity::discard);
            boom(player.position().add(0, 1, 0));
        });
        t = a + 100;
        onMe(t, 60);
        t = talk(t, 4, 2) + 10;

        at(t, () -> {
            unforceField();
            doom.setAnim(DoomVillain.IDLE);
        });
        return t + 20;
    }

    /** Scene 4, second half: started by /doom done once your cake is on the floor. */
    static int trap() {
        if (freshSets) {
            removeRoof(false);
            damageCastle(false);
        }
        time(18000);
        nightVision();
        final BlockPos cake = pitPos();
        temp(cake, Blocks.CAKE.defaultBlockState());
        final Vec3 k = new Vec3(cake.getX() + 0.5, cake.getY(), cake.getZ() + 0.5);
        // Doom walks to the cake from the roomy side of the castle
        Vec3 toCentre = C(16.5, 0, 14).subtract(k).multiply(1, 0, 1);
        final Vec3 side = toCentre.length() < 1 ? new Vec3(0, 0, -1) : toCentre.normalize();
        final Vec3 from = new Vec3(k.x + side.x * 4.5, C(0, 0, 0).y, k.z + side.z * 4.5);
        final Vec3 across = new Vec3(-side.z, 0, side.x);

        // Doom comes back through his portal
        Vec3 lookCake = k.add(0, 0.6, 0);
        openPortal(10, from.add(0, 2, 0), 2, 60);
        at(1, () -> still(clear(lookCake, k.add(across.x * 4 - side.x * 2, 2.6, across.z * 4 - side.z * 2)),
                from.add(0, 1.5, 0), 70));
        at(30, () -> {
            spawnDoom(from, 0f, DoomVillain.LAUGH);
            face(doom, k);
        });
        at(45, () -> {
            Vec3 head = from.add(0, 1.8, 0);
            still(clear(head, head.add(-side.x * 3.5 + across.x * 1.5, 0.4, -side.z * 3.5 + across.z * 1.5)), head, 80);
        });
        int t = talk(40, 4, 7) + 10;

        final int c = t;
        at(c, () -> {
            doom.setAnim(DoomVillain.IDLE);
            Vec3 look = k.add(0, 0.6, 0);
            still(clear(look, k.add(across.x * 4 - side.x * 2, 2.6, across.z * 4 - side.z * 2)), look, 80);
        });
        t = talk(c + 15, 4, 4) + 10;
        final int silence = t;
        at(silence, () -> {
            face(doom, k);
            doom.setAnim(DoomVillain.THINK);
            Net.music(player, true);
            Vec3 head = from.add(0, 1.8, 0);
            shot(clear(head, head.add(-side.x * 3 + across.x, 0.4, -side.z * 3 + across.z)),
                    clear(head, head.add(-side.x * 2 + across.x, 0.3, -side.z * 2 + across.z)), head, head, 140);
        });
        t = talk(silence + 40, 4, 5) + 10;
        final int walk = t;
        at(walk, () -> {
            doom.setAnim(DoomVillain.WALK);
            move(doom, k.add(side.x * 0.9, 0, side.z * 0.9), 60, 0, false);
            face(doom, k);
            Vec3 look = k.add(side.x * 2, 0.8, side.z * 2);
            still(clear(look, k.add(across.x * 6, 4, across.z * 6)), look, 60);
        });
        final int fall = walk + 62;
        at(fall, () -> {
            Net.music(player, false);
            openPit(cake);
            doom.setAnim(DoomVillain.FALL);
            move(doom, k.add(0, -3, 0), 25, 0, false);
            sound(SoundEvents.WOODEN_TRAPDOOR_OPEN, k, 3f, 0.6f);
            shot(k.add(0, 9, 3), k.add(0, 8, 2.5), k, k.add(0, -3, 0), 40);
        });
        talk(fall + 8, 4, 6);
        at(fall + 8, () -> doom.setAnim(DoomVillain.FALL));
        at(fall + 26, () -> {
            sound(SoundEvents.GENERIC_EXPLODE, k.add(0, -3, 0), 1f, 1.5f);
            particles(ParticleTypes.CLOUD, k.add(0, -2.5, 0), 40, 0.8, 0.05);
        });
        return fall + 8 + Timing.ticks(4, 6) + 25;
    }

    // ================================================================ 5. Final fight
    private static Vec3 spot = Vec3.ZERO;

    private static int fight() {
        removeRoof(false);
        damageCastle(false);
        final BlockPos cake = pitPos();
        final Vec3 k = new Vec3(cake.getX() + 0.5, cake.getY(), cake.getZ() + 0.5);
        openPit(cake);
        spawnDoom(k.add(0, -3, 0), 0f, DoomVillain.FALL);
        giveItem(new ItemStack(Items.CARROT));

        at(1, () -> shot(clear(k, k.add(7, 4, 9)), clear(k, k.add(5, 7, 11)), k, k.add(0, 5, 0), 80));
        at(20, () -> {
            doom.setAnim(DoomVillain.FLY);
            move(doom, k.add(0, 8, 0), 40, 0, false);
            sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, k, 4f, 0.6f);
        });
        for (int i = 20; i < 60; i += 2) at(i, () -> particles(ParticleTypes.FLAME, doom.position(), 12, 0.3, 0.02));
        at(40, () -> {
            Net.sky(player, 0.28f, 0.0f, 0.0f, 40, true);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, k.add(0, 10, 0), 6f, 0.6f);
        });
        int t = 75;
        at(t, () -> {
            face(doom, player.position());
            doom.setAnim(DoomVillain.BLAST);
            shot(k.add(-3.5, 8, 6.5), k.add(-2.5, 8.5, 5), k.add(0, 9.2, 0), k.add(0, 9.4, 0), 70);
        });
        t = talk(t, 5, 1);
        onMe(t, 60);
        t = talk(t, 5, 2);

        // Boss fight: Doom lands near you and keeps attacking
        final int f = t;
        at(f, () -> {
            Vec3 me = player.position();
            Vec3 d = C(16.5, 0, 14).subtract(me).multiply(1, 0, 1);
            d = d.length() < 1 ? new Vec3(0, 0, -1) : d.normalize();
            spot = new Vec3(me.x + d.x * 6, C(0, 0, 0).y, me.z + d.z * 6);
            undoPit(cake); // closed while nobody looks, so the police don't walk on air
            move(doom, spot, 20, 0, false);
            doom.setAnim(DoomVillain.FLY);
            Vec3 mid = me.add(spot).scale(0.5).add(0, 1, 0);
            Vec3 cam = clear(mid, mid.add(-d.z * 9, 3, d.x * 9));
            still(cam, mid, 110);
        });
        for (int n = 0; n < 3; n++) {
            final int hit = f + 28 + n * 28;
            at(hit, () -> {
                face(doom, player.position());
                doom.setAnim(DoomVillain.BLAST);
                sound(SoundEvents.EVOKER_CAST_SPELL, doom.position(), 2f, 0.8f);
            });
            for (int i = 0; i < 8; i++) {
                final double g = i / 7.0;
                at(hit + 6 + i, () -> particles(ParticleTypes.SOUL_FIRE_FLAME,
                        doom.position().add(0, 1.4, 0).lerp(player.position().add(0, 1, 0), g), 14, 0.15, 0.01));
            }
            at(hit + 14, () -> {
                sound(SoundEvents.PLAYER_HURT, player.position(), 2f, 1f);
                boom(player.position().add(0, 1, 0));
            });
            at(hit + 22, () -> doom.setAnim(DoomVillain.IDLE));
        }
        t = f + 120;

        // A portal opens outside the gate: police villagers and golems
        final int gate = t;
        openPortal(gate, C(16.5, 3, 32.5), 3, 150, Blocks.SEA_LANTERN, Blocks.LIGHT_BLUE_STAINED_GLASS, BLUE);
        at(gate, () -> still(C(16.5, 5, 18), C(16.5, 2, 32), 130));
        final List<DoomVillain> police = new ArrayList<>();
        final List<IronGolem> golems = new ArrayList<>();
        at(gate + 20, () -> {
            for (int i = 0; i < 9; i++) {
                DoomVillain p = Registry.POLICE.get().create(level);
                p.setAnim(DoomVillain.WALK);
                Vec3 start = C(14.5 + (i % 3) * 2, 0, 32.2);
                police.add(spawn(p, start, 180f));
                move(p, C(14.5 + (i % 3) * 2, 0, 22 + (i / 3) * 1.6), 60 + (i / 3) * 12, 0, true);
            }
            for (int i = 0; i < 3; i++) {
                IronGolem g = EntityType.IRON_GOLEM.create(level);
                g.setNoAi(true);
                g.setInvulnerable(true);
                golems.add(spawn(g, C(14 + i * 2.5, 0, 32.4), 180f));
                move(g, C(13.5 + i * 3, 0, 26), 110, 0, true);
            }
            sound(SoundEvents.VILLAGER_AMBIENT, C(16.5, 1, 30), 4f, 1f);
        });
        // Surround him
        final int around = gate + 125;
        at(around, () -> {
            for (int i = 0; i < police.size(); i++) {
                double angle = i * Math.PI * 2 / police.size();
                double r = 2.0 + (i % 2) * 0.8;
                move(police.get(i), spot.add(Math.cos(angle) * r, 0, Math.sin(angle) * r), 45, 0, true);
            }
            Vec3 look = spot.add(0, 1, 0);
            still(clear(look, spot.add(6, 5, 8)), look, 60);
        });
        at(around + 48, () -> {
            police.forEach(p -> {
                p.setAnim(DoomVillain.TALK);
                face(p, spot);
            });
            face(doom, police.get(0).position());
            doom.setAnim(DoomVillain.IDLE);
            Vec3 look = spot.add(0, 1.5, 0);
            still(clear(look, spot.add(-3, 2.5, 4.5)), look, 200);
        });
        t = talk(around + 50, 5, 6);
        t = talk(t, 5, 7);
        t = talk(t, 5, 8);

        // The beating
        final int beat = t;
        at(beat, () -> {
            police.forEach(p -> p.setAnim(DoomVillain.HIT));
            doom.setAnim(DoomVillain.FALL);
            Vec3 look = spot.add(0, 1, 0);
            shot(clear(look, spot.add(5, 4, 5)), clear(look, spot.add(-5, 4, 5)), look, look, 80);
        });
        for (int i = 0; i < 80; i += 8) {
            at(beat + i, () -> {
                particles(ParticleTypes.CRIT, doom.position().add(0, 1.3, 0), 15, 0.4, 0.3);
                sound(SoundEvents.PLAYER_ATTACK_STRONG, doom.position(), 3f, 0.8f + level.random.nextFloat() * 0.4f);
                sound(SoundEvents.VILLAGER_NO, doom.position(), 1f, 1.3f);
            });
        }
        t = beat + 85;
        at(t, () -> {
            police.forEach(p -> p.setAnim(DoomVillain.IDLE));
            doom.setAnim(DoomVillain.IDLE);
            Vec3 look = police.get(0).position().add(0, 1.5, 0);
            still(clear(look, look.add(look.subtract(doom.position()).normalize().scale(-2.5).add(0, 0.5, 0))), look, 50);
        });
        t = talk(t, 5, 3);
        onMe(t, 60);
        t = talk(t, 5, 4);

        // Golem launch
        final int go = t;
        at(go, () -> {
            move(golems.get(0), spot.add(0, 0, 1.6), 30, 0, true);
            Vec3 look = spot.add(0, 1.5, 0);
            still(clear(look, spot.add(7, 3, 4)), look, 40);
        });
        at(go + 34, () -> {
            IronGolem g = golems.get(0);
            face(g, doom.position());
            level.broadcastEntityEvent(g, (byte) 4);
            sound(SoundEvents.IRON_GOLEM_ATTACK, doom.position(), 4f, 0.8f);
        });
        at(go + 40, () -> {
            doom.setAnim(DoomVillain.LAUNCHED);
            move(doom, spot.add(0, 70, -22), 90, 0, false);
            boom(doom.position().add(0, 1, 0));
            Vec3 cam = spot.add(9, 1.5, 12);
            shot(cam, cam, spot.add(0, 2, 0), spot.add(0, 60, -17), 90);
        });
        for (int i = 42; i < 130; i += 2) at(go + i, () -> particles(ParticleTypes.CLOUD, doom.position(), 6, 0.2, 0.01));
        talk(go + 45, 5, 5);
        at(go + 132, () -> {
            particles(ParticleTypes.FLASH, doom.position(), 3, 0, 0);
            particles(ParticleTypes.FIREWORK, doom.position(), 80, 0.5, 0.2);
            doom.discard();
            Net.clearSky(player);
            sound(SoundEvents.VILLAGER_CELEBRATE, spot, 4f, 1f);
            Vec3 look = spot.add(0, 1, 0);
            still(clear(look, spot.add(6, 4, 8)), look, 60);
        });
        return go + 185;
    }

    // ================================================================ 6. Ending
    private static int ending() {
        removeRoof(false);
        time(11500);
        int t = 10;
        at(1, () -> shot(P(14, 8, 26), P(9.5, 3.5, 18), P(8, 4, 6), P(8, 2.5, 12), Timing.ticks(6, 1) + 10));
        t = talk(t, 6, 1) + 5;

        final int knock = t;
        at(knock, () -> {
            doors(false);
            still(P(10.5, 3, 4), P(8, 1.8, 10), 70);
        });
        for (int i = 0; i < 3; i++) {
            at(knock + 20 + i * 10, () -> sound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, P(8, 2, 10.5), 1f, 1.2f));
        }
        t = knock + 65;
        at(t, () -> {
            doors(true);
            sound(SoundEvents.WOODEN_DOOR_OPEN, P(8, 2, 10.5), 2f, 1f);
            ItemEntity paper = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.PAPER));
            paper.setNeverPickUp();
            spawn(paper, P(8, 1.1, 11.6), 0f);
            shot(P(9.5, 3, 14), P(8.8, 2.4, 13), P(8, 1.2, 11.6), P(8, 1.2, 11.6), 60);
        });
        t += 45;
        final int note = t;
        at(note, () -> Net.note(player, Script.NOTE, 100));
        t = note + 108;
        at(t, () -> {
            shot(P(8, 2.6, 16), P(8, 9, 30), P(8, 2.4, 12), P(8, 4, 8), Timing.ticks(6, 2));
        });
        return talk(t, 6, 2) + 30;
    }

    // ================================================================ set pieces

    /** Pulls a camera position forward if a wall is between it and what it looks at. */
    private static Vec3 clear(Vec3 look, Vec3 camera) {
        HitResult hit = level.clip(new ClipContext(look, camera,
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) return camera;
        return hit.getLocation().lerp(look, 0.1);
    }

    /** At time t, film yourself from the front, wherever you are standing. */
    private static void onMe(int t, int ticks) {
        at(t, () -> {
            Vec3 eyes = player.position().add(0, 1.5, 0);
            Vec3 ahead = Vec3.directionFromRotation(0f, player.getYRot());
            Vec3 camera = eyes.add(ahead.x * 3.2 - ahead.z * 0.7, 0.4, ahead.z * 3.2 + ahead.x * 0.7);
            still(clear(eyes, camera), eyes.add(0, -0.2, 0), ticks);
        });
    }

    private static BlockPos pitPos() {
        House.Data data = House.data(level);
        return data.pit != null ? data.pit : pos(C(16.5, 0, 12.5));
    }

    private static void boom(Vec3 p) {
        particles(ParticleTypes.EXPLOSION_EMITTER, p, 1, 0, 0);
        particles(ParticleTypes.LARGE_SMOKE, p, 30, 0.8, 0.05);
        sound(SoundEvents.GENERIC_EXPLODE, p, 3f, 1f);
    }

    private static void removeRoof(boolean explode) {
        Vec3 centre = P(8, House.ROOF_Y, 6.5);
        for (int y = 11; y >= House.ROOF_Y; y--) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 14; z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (level.getBlockState(pos).isAir()) continue;
                    if (!explode) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), House.FLAGS);
                        continue;
                    }
                    Vec3 out = Vec3.atCenterOf(pos).subtract(centre).multiply(1, 0, 1).normalize();
                    launch(pos, new Vec3(
                            out.x * 0.5 + (level.random.nextDouble() - 0.5) * 0.4,
                            0.8 + level.random.nextDouble() * 0.7,
                            out.z * 0.5 + (level.random.nextDouble() - 0.5) * 0.4));
                }
            }
        }
        if (!explode) return;
        for (int x = 3; x <= 13; x += 5) boom(P(x, House.ROOF_Y + 1, 6.5));
    }

    private static void blowStatue() {
        BlockPos[] box = House.statueBounds(level, House.data(level));
        if (box == null) return;
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(box[0], box[1])) {
            if (!level.getBlockState(p).isAir()) blocks.add(p.immutable());
        }
        int every = Math.max(1, blocks.size() / 300);
        for (int i = blocks.size() - 1; i >= 0; i--) {
            if (i % every == 0) {
                launch(blocks.get(i), new Vec3(level.random.nextDouble() - 0.5,
                        level.random.nextDouble() * 0.8, level.random.nextDouble() - 0.3));
            } else {
                level.setBlock(blocks.get(i), Blocks.AIR.defaultBlockState(), House.FLAGS);
            }
        }
        for (int y = box[0].getY(); y <= box[1].getY(); y += 12) {
            boom(new Vec3((box[0].getX() + box[1].getX()) / 2.0, y + 2, box[1].getZ()));
        }
    }

    // ---------------------------------------------------------------- sky and portal

    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.15f, 1f, 0.25f), 2f);

    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.2f, 0.5f, 1f), 2f);

    private static void greenSky(int fadeTicks) {
        Net.sky(player, 0.03f, 0.30f, 0.08f, fadeTicks, true);
    }

    /** A round green portal facing north-south. Grows from time t and closes after "open" ticks. */
    private static void openPortal(int t, Vec3 centre, int radius, int open) {
        openPortal(t, centre, radius, open, Blocks.VERDANT_FROGLIGHT, Blocks.LIME_STAINED_GLASS, GREEN);
    }

    private static void openPortal(int t, Vec3 centre, int radius, int open, Block rim, Block fill,
                                   DustParticleOptions dust) {
        final List<BlockPos> placed = new ArrayList<>();
        BlockPos c = pos(centre);
        for (int step = 1; step <= radius; step++) {
            final int r = step;
            at(t + (step - 1) * 5, () -> {
                for (int x = -r; x <= r; x++) {
                    for (int y = -r; y <= r; y++) {
                        BlockPos p = c.offset(x, y, 0);
                        double d = Math.sqrt(x * x + y * y);
                        if (d > r + 0.4 || !(level.getBlockState(p).isAir() || placed.contains(p))) continue;
                        temp(p, (d > r - 0.6 ? rim : fill).defaultBlockState());
                        placed.add(p);
                    }
                }
                sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, centre, 4f, 0.6f);
            });
        }
        for (int i = 0; i < open; i += 3) {
            final double turn = i * 0.15;
            at(t + i, () -> {
                for (int k = 0; k < 24; k++) {
                    double a = turn + k * Math.PI / 12;
                    particles(dust, centre.add(Math.cos(a) * (radius + 0.8), Math.sin(a) * (radius + 0.8), 0), 1, 0, 0);
                }
            });
        }
        at(t + open, () -> {
            placed.forEach(Director::undo);
            particles(dust, centre, 80, radius * 0.6, 0);
            sound(SoundEvents.ENDERMAN_TELEPORT, centre, 3f, 0.6f);
        });
    }

    /** The statue blast also takes the right half of the castle with it. */
    private static void damageCastle(boolean explode) {
        BlockPos base = House.Part.CASTLE.origin(House.data(level));
        int count = 0;
        for (int y = 21; y >= House.FLOOR + 1; y--) {
            for (int x = 20; x < 33; x++) {
                for (int z = 0; z < 30; z++) {
                    // jagged edge
                    if (x < 23 && (x + y + z) % 3 != 0 && y < 7) continue;
                    BlockPos pos = base.offset(x, y, z);
                    if (level.getBlockState(pos).isAir()) continue;
                    if (explode && ++count % 6 == 0) {
                        launch(pos, new Vec3(level.random.nextDouble() * 0.8,
                                0.4 + level.random.nextDouble() * 0.6, level.random.nextDouble() - 0.5));
                    } else {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), House.FLAGS);
                    }
                }
            }
        }
        if (explode) {
            boom(C(27, 2, 6));
            boom(C(27, 2, 20));
        }
    }

    private static final List<BlockPos> field = new ArrayList<>();

    private static void forceField(Vec3 centre) {
        field.clear();
        BlockPos c = pos(centre);
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    BlockPos p = c.offset(x, y, z);
                    if (d >= 2.6 && d < 3.5 && level.getBlockState(p).isAir()) {
                        temp(p, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                        field.add(p);
                    }
                }
            }
        }
        particles(ParticleTypes.ELECTRIC_SPARK, centre.add(0, 1.5, 0), 150, 1.6, 0.2);
        sound(SoundEvents.BEACON_ACTIVATE, centre, 3f, 1.4f);
    }

    private static void unforceField() {
        field.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), House.FLAGS));
        field.clear();
    }

    private static void openPit(BlockPos cake) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y >= -3; y--) temp(cake.offset(x, y, z), air);
            }
        }
        particles(ParticleTypes.POOF, Vec3.atBottomCenterOf(cake), 40, 0.8, 0.05);
    }

    private static void undoPit(BlockPos cake) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = -3; y <= 0; y++) undo(cake.offset(x, y, z));
            }
        }
    }

    private static void doors(boolean open) {
        for (int x = 7; x <= 8; x++) {
            for (int y = 1; y <= 2; y++) {
                BlockPos p = origin.offset(x, y, 10);
                BlockState s = level.getBlockState(p);
                if (s.hasProperty(DoorBlock.OPEN)) level.setBlock(p, s.setValue(DoorBlock.OPEN, open), House.FLAGS);
            }
        }
    }
}
