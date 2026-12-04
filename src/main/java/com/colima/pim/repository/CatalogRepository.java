package com.colima.pim.repository;

import com.colima.pim.config.StorageProperties;
import com.colima.pim.model.Brand;
import com.colima.pim.model.Product;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class CatalogRepository {

    private static final String ACTIVE_PRODUCTS = """
            FROM product p
            JOIN brand b ON b.id = p.brand_id
            JOIN category c ON c.id = p.category_id
            JOIN site_stock ss ON ss.product_id = p.id AND ss.site_id = :siteId
            LEFT JOIN media_asset m ON m.id = p.image_id
            WHERE p.active AND b.active
            """;

    private final JdbcClient jdbc;

    private final String mediaBaseUrl;

    public CatalogRepository(JdbcClient jdbc, StorageProperties storage) {
        this.jdbc = jdbc;
        this.mediaBaseUrl = storage.publicBaseUrl();
    }

    public List<Brand> findActiveBrands() {
        return jdbc.sql("SELECT id, name FROM brand WHERE active ORDER BY lower(name), id")
                .query((rs, row) -> new Brand(rs.getLong("id"), rs.getString("name")))
                .list();
    }

    // A null brandId means all brands
    public List<Product> findActiveProducts(long siteId, Long brandId, int limit, long offset) {
        Map<String, Object> params = filterParams(siteId, brandId);
        params.put("limit", limit);
        params.put("offset", offset);
        params.put("mediaBaseUrl", mediaBaseUrl);
        String sql = """
                SELECT p.id, p.sku, p.name, p.description, b.id AS brand_id, b.name AS brand_name,
                       c.name AS category, p.unit, p.price, p.min_quantity, ss.stock,
                       :mediaBaseUrl || '/' || m.bucket || '/' || m.object_key AS image_url
                """ + ACTIVE_PRODUCTS + brandFilter(brandId)
                + "ORDER BY lower(p.name), p.id LIMIT :limit OFFSET :offset";
        return jdbc.sql(sql).params(params).query((rs, row) -> toProduct(rs)).list();
    }

    public long countActiveProducts(long siteId, Long brandId) {
        return jdbc.sql("SELECT count(*) " + ACTIVE_PRODUCTS + brandFilter(brandId))
                .params(filterParams(siteId, brandId))
                .query(Long.class)
                .single();
    }

    private static String brandFilter(Long brandId) {
        return brandId == null ? "" : "AND b.id = :brandId\n";
    }

    private static Map<String, Object> filterParams(long siteId, Long brandId) {
        Map<String, Object> params = new HashMap<>();
        params.put("siteId", siteId);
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
