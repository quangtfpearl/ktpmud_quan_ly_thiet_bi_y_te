package vn.edu.qltbyt.common;

import java.util.List;

public record PageResult<T>(List<T> items, int page, int size, long totalItems, long totalPages) {
    public static <T> PageResult<T> of(List<T> items, int page, int size, long total) { return new PageResult<>(items, page, size, total, (total + size - 1)/size); }
    public static void validate(int page, int size) { if (page<0 || size<1 || size>100) throw ApiException.bad("page phải từ 0; size từ 1 đến 100."); }
}
