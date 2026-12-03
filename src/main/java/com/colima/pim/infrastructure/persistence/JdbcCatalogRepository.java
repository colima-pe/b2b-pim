package com.colima.pim.infrastructure.persistence;

import com.colima.pim.domain.Brand;
import com.colima.pim.domain.CatalogRepository;
import com.colima.pim.domain.Product;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
class JdbcCatalogRepository implements CatalogRepository {

    private static final String ACTIVE_PRODUCTS = """
            FROM product p
            JOIN brand b ON b.id = p.brand_id
            JOIN category c ON c.id = p.category_id
            WHERE p.active AND b.active
            """;

    private final JdbcClient jdbc;

    JdbcCatalogRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Brand> findActiveBrands() {
        return jdbc.sql("SELECT id, name FROM brand WHERE active ORDER BY lower(name), id")
                .query((rs, row) -> new Brand(rs.getLong("id"), rs.getString("name")))
                .list();
    }

    @Override
    public List<Product> findActiveProducts(Long brandId, int limit, long offset) {
        Map<String, Object> params = filterParams(brandId);
        params.put("limit", limit);
        params.put("offset", offset);
        String sql = """
                SELECT p.id, p.sku, p.name, p.description, b.id AS brand_id, b.name AS brand_name,
                       c.name AS category, p.unit, p.price, p.min_quantity, p.stock, p.image_url
                """ + ACTIVE_PRODUCTS + brandFilter(brandId)
                + "ORDER BY lower(p.name), p.id LIMIT :limit OFFSET :offset";
        return jdbc.sql(sql).params(params).query((rs, row) -> toProduct(rs)).list();
    }

    @Override
    public long countActiveProducts(Long brandId) {
        return jdbc.sql("SELECT count(*) " + ACTIVE_PRODUCTS + brandFilter(brandId))
                .params(filterParams(brandId))
                .query(Long.class)
                .single();
    }

    private static String brandFilter(Long brandId) {
        return brandId == null ? "" : "AND b.id = :brandId\n";
    }

    private static Map<String, Object> filterParams(Long brandId) {
        Map<String, Object> params = new HashMap<>();
        if (brandId != null) {
            params.put("brandId", brandId);
        }
        return params;
    }

    private static Product toProduct(ResultSet rs) throws SQLException {
        return new Product(
                rs.getLong("id"),
                rs.getString("sku"),
                rs.getString("name"),
                rs.getString("description"),
                new Brand(rs.getLong("brand_id"), rs.getString("brand_name")),
                rs.getString("category"),
                rs.getString("unit"),
                rs.getBigDecimal("price"),
                rs.getInt("min_quantity"),
                rs.getInt("stock"),
                rs.getString("image_url"));
    }
}
