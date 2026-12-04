package com.campus.market.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 发布或修改商品请求
 */
public class ProductForm {
    public String name;
    public String category;
    public String size;
    public BigDecimal price;
    public BigDecimal originalPrice;
    public Integer stock;
    public String description;
    public String condition;
    public Integer negotiable;
    public List<String> images;
}
