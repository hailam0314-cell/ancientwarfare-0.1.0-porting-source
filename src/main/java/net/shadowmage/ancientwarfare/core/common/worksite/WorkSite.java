package net.shadowmage.ancientwarfare.core.common.worksite;

import net.shadowmage.ancientwarfare.core.common.npc.NpcWorkType;

public interface WorkSite {
    boolean hasWork();

    void addEnergyFromWorker(WorkerAccess worker);

    NpcWorkType getWorkType();
}
