package net.hwyz.iov.cloud.mkt.crm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 物理分页视图。
 *
 * @param <T> 条目类型
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmPageView<T> {

    private List<T> items;

    private long total;

    private int page;

    private int size;

    /**
     * 映射分页条目并保留分页元数据
     *
     * @param items  条目
     * @param total  总数
     * @param page   页码
     * @param size   页大小
     * @param mapper 映射函数
     * @param <S>    源类型
     * @param <T>    目标类型
     * @return 分页视图
     */
    public static <S, T> CrmPageView<T> of(List<S> items, long total, int page, int size,
                                           Function<S, T> mapper) {
        return CrmPageView.<T>builder()
                .items(items.stream().map(mapper).collect(Collectors.toList()))
                .total(total)
                .page(page)
                .size(size)
                .build();
    }
}
