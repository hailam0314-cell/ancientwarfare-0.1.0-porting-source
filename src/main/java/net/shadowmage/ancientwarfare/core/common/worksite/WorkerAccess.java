package net.shadowmage.ancientwarfare.core.common.worksite;

import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;

public interface WorkerAccess {
    float getWorkEffectiveness(NpcWorkType type);

    boolean canWorkAt(NpcWorkType type);

    double getWorkRangeSq();
}
