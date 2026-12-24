package net.hwyz.iov.cloud.mkt.crm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmPage;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicle;
import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmTestDriveVehicleQuery;

import java.util.Optional;

/**
 * 试驾车资源仓储（领域定义，基础设施实现）。
 *
 * @author hwyz_leo
 */
public interface CrmTestDriveVehicleRepository {

    /**
     * 新增试驾车资源
     *
     * @param vehicle 试驾车资源
     */
    void insert(CrmTestDriveVehicle vehicle);

    /**
     * 按主键查询
     *
     * @param id 主键
     * @return 试驾车资源
     */
    Optional<CrmTestDriveVehicle> findById(Long id);

    /**
     * 是否存在启用的试驾车资源（门店 × 车型）
     *
     * @param dealershipCode 门店 code
     * @param seriesCode     车系 code
     * @return 是否存在
     */
    boolean existsEnabled(String dealershipCode, String seriesCode);

    /**
     * 更新试驾车资源
     *
     * @param vehicle 试驾车资源
     * @return 影响行数
     */
    int update(CrmTestDriveVehicle vehicle);

    /**
     * 删除试驾车资源
     *
     * @param id 主键
     * @return 影响行数
     */
    int deleteById(Long id);

    /**
     * 分页查询（SQL 物理分页）
     *
     * @param query 查询条件
     * @return 分页结果
     */
    CrmPage<CrmTestDriveVehicle> search(CrmTestDriveVehicleQuery query);
}
