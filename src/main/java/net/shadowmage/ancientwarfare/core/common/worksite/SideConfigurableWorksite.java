package net.shadowmage.ancientwarfare.core.common.worksite;

import java.util.Map;

public interface SideConfigurableWorksite {
    WorksiteInventoryAccess getSideAccess(WorksiteRelativeSide side);

    void setSideAccess(WorksiteRelativeSide side, WorksiteInventoryAccess access);

    Map<WorksiteRelativeSide, WorksiteInventoryAccess> getSideAccessMap();
}
