package net.shadowmage.ancientwarfare.core.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.shadowmage.ancientwarfare.core.common.npc.NpcCommandType;
import net.shadowmage.ancientwarfare.core.item.CommandBatonItem;

final class CombatGroupController {
    private static final int FORMATION_COLUMNS = 4;
    private static final double FORMATION_SPACING = 3.25D;
    private static final double ENGAGEMENT_SEARCH_RANGE = 40.0D;

    private CombatGroupController() {}

    static void tick(PlayerOwnedNpcEntity commander) {
        if (commander.level().isClientSide || !(commander.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack baton = commander.getMainHandItem();
        if (!CommandBatonItem.isCombatGroupMode(baton)) {
            return;
        }

        List<UUID> selected = CommandBatonItem.getCombatGroupNpcs(baton);
        if (selected.isEmpty()) {
            return;
        }
        List<GroupMember> members = resolveMembers(level, commander, selected);
        assignFormation(commander, members);
        coordinateEngagement(commander, members);
    }

    private static List<GroupMember> resolveMembers(ServerLevel level, PlayerOwnedNpcEntity commander, List<UUID> selected) {
        List<GroupMember> members = new ArrayList<>();
        for (int order = 0; order < selected.size(); order++) {
            Entity entity = level.getEntity(selected.get(order));
            if (!(entity instanceof PlayerOwnedNpcEntity npc) || npc == commander || !npc.isAlive()
                    || !npc.getOwner().equals(commander.getOwner())
                    || (!(npc instanceof CombatNpcEntity) && !(npc instanceof SiegeEngineerNpcEntity))) {
                continue;
            }
            if (commander instanceof SiegeEngineerNpcEntity && !(npc instanceof SiegeEngineerNpcEntity)) {
                continue;
            }
            if (npc.isCombatGroupCommander()) {
                continue;
            }
            if (!npc.canJoinCombatGroup(commander)) {
                continue;
            }
            members.add(new GroupMember(npc, formationRank(npc), order));
        }
        members.sort(Comparator.comparingInt(GroupMember::rank).thenComparingInt(GroupMember::selectionOrder));
        return members;
    }

    private static void assignFormation(PlayerOwnedNpcEntity commander, List<GroupMember> members) {
        int rearRow = 1;
        for (int rank = 0; rank <= 2; rank++) {
            int formationRank = rank;
            List<GroupMember> roleMembers = members.stream()
                    .filter(member -> member.rank() == formationRank).toList();
            for (int start = 0; start < roleMembers.size(); start += FORMATION_COLUMNS) {
                int rowSize = Math.min(FORMATION_COLUMNS, roleMembers.size() - start);
                for (int column = 0; column < rowSize; column++) {
                    double lateral = (column - (rowSize - 1) / 2.0D) * FORMATION_SPACING;
                    roleMembers.get(start + column).npc().assignCombatGroupFormation(
                            commander, lateral, rearRow * FORMATION_SPACING);
                }
                rearRow++;
            }
        }
    }

    private static void coordinateEngagement(PlayerOwnedNpcEntity commander, List<GroupMember> members) {
        LivingEntity commanderTarget = commander.getTarget();
        if (commanderTarget == null || !commanderTarget.isAlive()) {
            return;
        }
        AABB searchBox = commander.getBoundingBox().inflate(ENGAGEMENT_SEARCH_RANGE);
        List<LivingEntity> nearbyEnemies = new ArrayList<>(commander.level().getEntitiesOfClass(
                LivingEntity.class, searchBox,
                target -> target instanceof Monster || target instanceof FactionNpcEntity));
        if (!nearbyEnemies.contains(commanderTarget)) {
            nearbyEnemies.add(commanderTarget);
        }

        Map<UUID, Integer> assignments = new HashMap<>();
        assignments.put(commanderTarget.getUUID(), 1);
        for (GroupMember groupMember : members) {
            PlayerOwnedNpcEntity member = groupMember.npc();
            LivingEntity currentTarget = member.getTarget();
            if (member.getCurrentCommand() != NpcCommandType.NONE
                    || currentTarget != null && currentTarget.isAlive()) {
                if (currentTarget != null && currentTarget.isAlive()) {
                    assignments.merge(currentTarget.getUUID(), 1, Integer::sum);
                }
                continue;
            }
            double range = member instanceof SiegeEngineerNpcEntity ? SiegeEngineerBrain.ENEMY_SEARCH_RANGE
                    : Math.max(24.0D, member.getAttributeValue(Attributes.FOLLOW_RANGE));
            LivingEntity chosen = nearbyEnemies.stream()
                    .filter(target -> validTargetFor(member, target, target == commanderTarget))
                    .filter(target -> member.distanceToSqr(target) <= range * range)
                    .min(Comparator.comparingDouble(target -> member.distanceToSqr(target)
                            + assignments.getOrDefault(target.getUUID(), 0) * 144.0D))
                    .orElse(null);
            if (chosen != null) {
                member.setTarget(chosen);
                assignments.merge(chosen.getUUID(), 1, Integer::sum);
            }
        }
    }

    private static boolean validTargetFor(PlayerOwnedNpcEntity member, LivingEntity target, boolean commandedTarget) {
        if (target == null || !target.isAlive() || target == member || member.isAlliedTo(target)
                || target instanceof PlayerOwnedNpcEntity) {
            return false;
        }
        if (target instanceof Player player) {
            return commandedTarget && !player.isCreative()
                    && member.getOwner().map(owner -> !owner.equals(player.getUUID())).orElse(true);
        }
        if (target instanceof FactionNpcEntity factionNpc) {
            return factionNpc.isHostileTowards(member);
        }
        return target instanceof Monster;
    }

    private static int formationRank(PlayerOwnedNpcEntity npc) {
        if (npc instanceof SiegeEngineerNpcEntity) {
            return 2;
        }
        if (npc.getMainHandItem().getItem() instanceof BowItem
                || npc.getMainHandItem().getItem() instanceof CrossbowItem) {
            return 1;
        }
        return 0;
    }

    private record GroupMember(PlayerOwnedNpcEntity npc, int rank, int selectionOrder) {}
}
