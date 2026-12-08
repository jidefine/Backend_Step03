package com.sparta.bootcamp.msa_example.domain.product.repository;

import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.common.exception.ServiceExceptionCode;
import com.sparta.bootcamp.msa_example.domain.product.dto.ProductSearchResponse;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ProductSearchRepository {

  // ORDER BY 뒤의 컬럼명은 파라미터 바인딩(?)을 쓸 수 없으므로 허용 목록으로만 검증한다
  private static final Set<String> SORTABLE_COLUMNS = Set.of("name", "price", "created_at");

  private static final RowMapper<ProductSearchResponse> PRODUCT_ROW_MAPPER = (rs, rowNum) ->
      ProductSearchResponse.builder()
          .id(rs.getLong("id"))
          .name(rs.getString("name"))
          .price(rs.getBigDecimal("price"))
          .build();

  private final JdbcTemplate jdbcTemplate;

  public List<ProductSearchResponse> searchByName(String name) {
    String sql = "SELECT id, name, price FROM products WHERE name = ?";
    return jdbcTemplate.query(sql, PRODUCT_ROW_MAPPER, name);
  }

  public List<ProductSearchResponse> searchAll(String sort) {
    if (!SORTABLE_COLUMNS.contains(sort)) {
      throw new ServiceException(ServiceExceptionCode.INVALID_SORT_PARAMETER);
    }
    String sql = "SELECT id, name, price FROM products ORDER BY " + sort;
    return jdbcTemplate.query(sql, PRODUCT_ROW_MAPPER);
  }
}
