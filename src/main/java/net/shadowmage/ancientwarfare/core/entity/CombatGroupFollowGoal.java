package net.shadowmage.ancientwarfare.core.entity;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class CombatGroupFollowGoal extends Goal {
    private static final double STOP_DISTANCE_SQ = 1.5D * 1.5D;
    private final PlayerOwnedNpcEntity npc;
    private int repathTicks;

    CombatGroupFollowGoal(PlayerOwnedNpcEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return npc.shouldFollowCombatGroupFormation()
                && npc.getCombatGroupFormationPosition()
                        .map(position -> moverPosition().distanceToSqr(position) > STOP_DISTANCE_SQ)
                        .orElse(false);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        repathTicks = 0;
    }

    @Override
    public void tick() {
        Vec3 destination = npc.getCombatGroupFormationPosition().orElse(null);
        if (destination == null) {
            return;
        }
        npc.getLookControl().setLookAt(destination.x, destination.y, destination.z);
        if (npc.isPassenger()) {
            return;
        }
        if (repathTicks-- <= 0 || npc.getNavigation().isDone()) {
            double distance = npc.position().distanceTo(destination);
            double speed = distance > 12.0D ? npc.playerSprintNavigationSpeed() * 1.2D
                    : npc.playerWalkNavigationSpeed();
            npc.getNavigation().moveTo(destination.x, destination.y, destination.z, speed);
            repathTicks = 8;
        }
    }

    @Override
    public void stop() {
        repathTicks = 0;
        if (npc.shouldFollowCombatGroupFormation()) {
            npc.getNavigation().stop();
        }
    }

    private Vec3 moverPosition() {
        return npc.getVehicle() == null ? npc.position() : npc.getVehicle().position();
    }
}
