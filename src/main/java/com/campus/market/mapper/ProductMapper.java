package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.market.entity.Product;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 商品 Mapper
 * 商品搜索使用动态 SQL，排序表达式由服务层从白名单中选取后传入
 */
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 分页搜索在售商品
     * sortExpr 为排序表达式片段，来源为服务层白名单，不接收前端原始字符串
     */
    @Select("<script>" +
            "SELECT p.* FROM product p " +
            "WHERE p.status = 1 " +
            "<if test='keyword != null and keyword != \"\"'> AND p.name LIKE CONCAT('%', #{keyword}, '%') </if>" +
            "<if test='category != null and category != \"\"'> AND p.category = #{category} </if>" +
            "<if test='sellerId != null'> AND p.seller_id = #{sellerId} </if>" +
            "ORDER BY ${sortExpr}" +
            "</script>")
    IPage<Product> searchProducts(IPage<Product> page,
                                  @Param("keyword") String keyword,
                                  @Param("category") String category,
                                  @Param("sellerId") Long sellerId,
                                  @Param("sortExpr") String sortExpr);

    /**
     * 条件扣减库存，库存不足或商品不在售时返回 0，用于防止并发超卖
     * 库存扣到 0 时自动置为已售出锁定状态
     */
    @Update("UPDATE product SET stock = stock - #{quantity}, sold = sold + #{quantity}, " +
            "status = CASE WHEN stock - #{quantity} <= 0 THEN 3 ELSE status END, update_time = NOW() " +
            "WHERE id = #{productId} AND status = 1 AND stock >= #{quantity}")
    int deductStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);
}
