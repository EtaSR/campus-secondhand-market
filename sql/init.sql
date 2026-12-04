-- 校园二手商品交易平台数据库初始化脚本
-- MySQL 8.0
-- 默认数据库名为 campus_market。如需使用其他名称作为库名，
-- 请同时修改本脚本下方的建库语句和 application.yml 中的连接串.
SET NAMES utf8mb4;

DROP DATABASE IF EXISTS `campus_market`;
CREATE DATABASE `campus_market` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `campus_market`;

-- 用户表，普通用户、商家、管理员共用
CREATE TABLE `user` (
    `id`           BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户id',
    `username`     VARCHAR(50) NOT NULL COMMENT '登录用户名',
    `password`     VARCHAR(100) NOT NULL COMMENT '密码',
    `real_name`    VARCHAR(50) DEFAULT NULL COMMENT '姓名',
    `phone`        VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `email`        VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `city`         VARCHAR(50) DEFAULT NULL COMMENT '城市',
    `gender`       TINYINT DEFAULT NULL COMMENT '性别 0女 1男',
    `bank_account` VARCHAR(20) DEFAULT NULL COMMENT '银行账号16位',
    `role`         TINYINT NOT NULL DEFAULT 0 COMMENT '角色 0普通用户 1商家 2管理员',
    `status`       TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0待审核 1正常 2封禁 3永久封禁 4关店',
    `ban_until`    DATETIME DEFAULT NULL COMMENT '限时封禁到期时间',
    `balance`      DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '钱包余额',
    `points`       INT NOT NULL DEFAULT 0 COMMENT '积分',
    `level`        TINYINT NOT NULL DEFAULT 0 COMMENT '商家等级1到5，普通用户为0',
    `shop_name`    VARCHAR(100) DEFAULT NULL COMMENT '店铺名称',
    `license_img`  VARCHAR(255) DEFAULT NULL COMMENT '营业执照图片地址',
    `id_card_img`  VARCHAR(255) DEFAULT NULL COMMENT '身份证图片地址',
    `create_time`  DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time`  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 商品表
CREATE TABLE `product` (
    `id`             BIGINT NOT NULL AUTO_INCREMENT,
    `seller_id`      BIGINT NOT NULL COMMENT '卖家id',
    `name`           VARCHAR(100) NOT NULL COMMENT '商品名称',
    `category`       VARCHAR(50) DEFAULT NULL COMMENT '分类',
    `size`           VARCHAR(50) DEFAULT NULL COMMENT '尺寸大小',
    `price`          DECIMAL(10,2) NOT NULL COMMENT '价格',
    `original_price` DECIMAL(10,2) DEFAULT NULL COMMENT '原价',
    `stock`          INT NOT NULL DEFAULT 1 COMMENT '数量',
    `sold`           INT NOT NULL DEFAULT 0 COMMENT '历史销量',
    `description`    TEXT COMMENT '使用说明',
    `condition`      VARCHAR(20) DEFAULT NULL COMMENT '新旧程度',
    `negotiable`     TINYINT NOT NULL DEFAULT 0 COMMENT '是否允许议价 0否 1是',
    `status`         TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0待审核 1在售 2已下架 3已售出锁定',
    `banner`         TINYINT NOT NULL DEFAULT 0 COMMENT '是否轮播推荐位 0否 1是',
    `create_time`    DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time`    DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_seller` (`seller_id`),
    KEY `idx_status` (`status`),
    KEY `idx_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- 商品图片表，一个商品多张图片
CREATE TABLE `product_image` (
    `id`         BIGINT NOT NULL AUTO_INCREMENT,
    `product_id` BIGINT NOT NULL COMMENT '商品id',
    `url`        VARCHAR(255) NOT NULL COMMENT '图片地址',
    PRIMARY KEY (`id`),
    KEY `idx_product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片表';

-- 购物车表
CREATE TABLE `cart` (
    `id`          BIGINT NOT NULL AUTO_INCREMENT,
    `user_id`     BIGINT NOT NULL COMMENT '用户id',
    `product_id`  BIGINT NOT NULL COMMENT '商品id',
    `quantity`    INT NOT NULL DEFAULT 1 COMMENT '数量',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

-- 订单表，一键下单时按卖家拆分订单
CREATE TABLE `orders` (
    `id`                BIGINT NOT NULL AUTO_INCREMENT,
    `order_no`          VARCHAR(30) NOT NULL COMMENT '订单号',
    `buyer_id`          BIGINT NOT NULL COMMENT '买家id',
    `seller_id`         BIGINT NOT NULL COMMENT '卖家id',
    `total_amount`      DECIMAL(10,2) NOT NULL COMMENT '商品总金额',
    `points_used`       INT NOT NULL DEFAULT 0 COMMENT '使用积分',
    `points_amount`     DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '积分抵扣金额',
    `pay_amount`        DECIMAL(10,2) NOT NULL COMMENT '实付金额',
    `escrow_amount`     DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '系统中间账户托管金额',
    `status`            TINYINT NOT NULL DEFAULT 0 COMMENT '状态 4待发货 0待收货 1已完成 2退货申请中 3已退货',
    `confirm_time`      DATETIME DEFAULT NULL COMMENT '确认收货时间',
    `auto_confirm_time` DATETIME DEFAULT NULL COMMENT '自动确认收货时间',
    `create_time`       DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time`       DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `order_award_points` INT DEFAULT 0 COMMENT '订单奖励积分（下单赠送）',
    `fee_amount` DECIMAL(10,2) DEFAULT 0 COMMENT '平台扣除手续费',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_buyer` (`buyer_id`),
    KEY `idx_seller` (`seller_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 订单明细表，保存下单时商品快照
CREATE TABLE `order_item` (
    `id`           BIGINT NOT NULL AUTO_INCREMENT,
    `order_id`     BIGINT NOT NULL COMMENT '订单id',
    `product_id`   BIGINT NOT NULL COMMENT '商品id',
    `seller_id`    BIGINT NOT NULL COMMENT '卖家id',
    `product_name` VARCHAR(100) NOT NULL COMMENT '商品名称快照',
    `image`        VARCHAR(255) DEFAULT NULL COMMENT '封面图快照',
    `price`        DECIMAL(10,2) NOT NULL COMMENT '成交单价快照',
    `quantity`     INT NOT NULL COMMENT '数量',
    PRIMARY KEY (`id`),
    KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- 评价表，商品评分与服务态度评分
CREATE TABLE `review` (
    `id`              BIGINT NOT NULL AUTO_INCREMENT,
    `order_id`        BIGINT NOT NULL COMMENT '订单id',
    `product_id`      BIGINT NOT NULL COMMENT '商品id',
    `buyer_id`        BIGINT NOT NULL COMMENT '买家id',
    `seller_id`       BIGINT NOT NULL COMMENT '卖家id',
    `product_rating`  TINYINT NOT NULL COMMENT '商品五星评分1到5',
    `service_rating`  TINYINT NOT NULL COMMENT '服务态度评分1到5',
    `content`         VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    `img_url` VARCHAR(255) NULL COMMENT '评价图片地址',
    `create_time`     DATETIME DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (`id`),
    KEY `idx_product` (`product_id`),
    KEY `idx_seller` (`seller_id`),
    KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

-- 商家对买家的评价表，同一订单只能评价一次，用于计算买家的商家好评率
CREATE TABLE `buyer_review` (
    `id`          BIGINT NOT NULL AUTO_INCREMENT,
    `order_id`    BIGINT NOT NULL COMMENT '订单id',
    `seller_id`   BIGINT NOT NULL COMMENT '商家id',
    `buyer_id`    BIGINT NOT NULL COMMENT '买家id',
    `rating`      TINYINT NOT NULL COMMENT '商家给买家的评分1到5',
    `content`     VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order` (`order_id`),
    KEY `idx_buyer` (`buyer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家对买家的评价表';

-- 钱包流水表
CREATE TABLE `wallet_log` (
    `id`            BIGINT NOT NULL AUTO_INCREMENT,
    `user_id`       BIGINT NOT NULL COMMENT '用户id',
    `type`          TINYINT NOT NULL COMMENT '类型 1充值 2消费 3结算入账 4退款 5手续费',
    `amount`        DECIMAL(10,2) NOT NULL COMMENT '金额，正入账负出账',
    `balance_after` DECIMAL(10,2) NOT NULL COMMENT '变动后余额',
    `order_id`      BIGINT DEFAULT NULL COMMENT '关联订单',
    `remark`        VARCHAR(200) DEFAULT NULL COMMENT '备注',
    `create_time`   DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包流水表';

-- 拉黑表，blocker_id 为 0 表示平台拉黑
CREATE TABLE `blacklist` (
    `id`              BIGINT NOT NULL AUTO_INCREMENT,
    `blocker_id`      BIGINT NOT NULL DEFAULT 0 COMMENT '拉黑发起方 0平台 其他为商家id',
    `blocked_user_id` BIGINT NOT NULL COMMENT '被拉黑用户id',
    `create_time`     DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_blocked` (`blocked_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拉黑表';

-- 操作日志表
CREATE TABLE IF NOT EXISTS `operation_log` (
    `id`            BIGINT NOT NULL AUTO_INCREMENT,
    `operator_id`   BIGINT NOT NULL COMMENT '操作人id',
    `operator_name` VARCHAR(50) DEFAULT NULL COMMENT '操作人用户名',
    `action`        VARCHAR(50) NOT NULL COMMENT '操作类型',
    `detail`        VARCHAR(255) DEFAULT NULL COMMENT '操作详情',
    `create_time`   DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- 初始数据
-- 注意：以下演示账号的手机号、邮箱、银行卡号、姓名均为虚构的占位数据，仅用于本地演示。
-- 演示密码全部为明文 123456，便于课程演示直接登录；正式部署前必须修改或删除这些账号，
-- 并按 README 的安全提示改造为加密存储。切勿在真实环境中使用这些凭据。
-- 管理员账号 admin 密码 123456
INSERT INTO `user` (username, password, real_name, role, status, balance, points, level)
VALUES ('admin', '123456', '系统管理员', 2, 1, 0.00, 0, 0);

-- 演示商家账号 merchant 密码 123456，已审核，1级商家
INSERT INTO `user` (username, password, real_name, phone, email, city, gender, bank_account,
                    role, status, balance, points, level, shop_name)
VALUES ('merchant', '123456', '张三', '13800000001', 'merchant@test.com', '北京', 1,
        '6222000000000001', 1, 1, 100.00, 0, 1, '336学生书店');

-- 演示普通用户账号 user 密码 123456，已审核
INSERT INTO `user` (username, password, real_name, phone, email, city, gender, bank_account,
                    role, status, balance, points)
VALUES ('user', '123456', '李四', '13800000002', 'user@test.com', '北京', 0,
        '6222000000000002', 0, 1, 200.00, 150);

-- 演示商品数据，图片为空，实际使用时通过发布页面上传
INSERT INTO `product` (seller_id, name, category, price, original_price, stock, sold,
                       description, `condition`, negotiable, status, banner)
VALUES
    (2, '高等数学教材第七版上册', '图书', 15.00, 45.00, 3, 12, '使用一学期，笔记较少，无缺页', '八成新', 0, 1, 1),
    (2, '小米台灯 Lite', '生活用品', 39.00, 59.00, 2, 5, '宿舍用了一年，功能正常', '九成新', 1, 1, 1),
    (2, '罗技 K380 蓝牙键盘', '数码', 75.00, 199.00, 1, 20, '按键无磨损，电池仓干净', '九成新', 0, 1, 0),
    (2, '羽毛球拍两只装', '运动', 50.00, 120.00, 4, 8, '拍线去年新换，附拍包', '八成新', 1, 1, 0),
    (2, '考研英语一真题套卷', '图书', 20.00, 60.00, 5, 30, '只有第一套做了，其余全新', '全新', 0, 0, 0),
    (2, '蓝牙耳机 漫步者声迈X2', '数码', 60.00, 129.00, 2, 3, '音质正常，含原装充电线', '八成新', 1, 1, 0);

TRUNCATE TABLE product_image;
-- 商品id=1 高等数学教材第七版上册
INSERT INTO product_image(product_id, url) VALUES (1,'/img/mathbook.png');
-- 商品id=2 小米台灯 Lite
INSERT INTO product_image(product_id, url) VALUES (2,'/img/lamp.png');
-- 商品id=3 罗技 K380 蓝牙键盘
INSERT INTO product_image(product_id, url) VALUES (3,'/img/keyboard.png');
-- 商品id=4 羽毛球拍两只装
INSERT INTO product_image(product_id, url) VALUES (4,'/img/badminton.png');
-- 商品id=5 考研英语一真题套卷
INSERT INTO product_image(product_id, url) VALUES (5,'/img/english.png');
-- 商品id=6 蓝牙耳机 漫步者声迈X2
INSERT INTO product_image(product_id, url) VALUES (6,'/img/headset.png');

-- 额外演示商家，用于演示多店铺、多商品和首页翻页
INSERT INTO `user` (username, password, real_name, phone, email, city, gender, bank_account,
                    role, status, balance, points, level, shop_name)
VALUES
    ('bookshop', '123456', '王五', '13800000003', 'book@test.com', '哈尔滨', 1, '6222000000000003', 1, 1, 80.00, 0, 2, '知行二手书店'),
    ('digishop', '123456', '赵六', '13800000004', 'digi@test.com', '西安', 0, '6222000000000004', 1, 1, 120.00, 0, 3, '拾光数码小铺');

SET @s1 = (SELECT id FROM `user` WHERE username = 'bookshop');
SET @s2 = (SELECT id FROM `user` WHERE username = 'digishop');

INSERT INTO `product` (seller_id, name, category, `size`, price, original_price, stock, sold,
                       description, `condition`, negotiable, status, banner)
VALUES
    (@s1, '大学英语四级真题', '图书', '26x18 cm', 15.50, 40.00, 4, 30, '做过两套，其余全新', '八成新', 0, 1, 0),
    (@s1, '线性代数辅导讲义', '图书', '26x18 cm', 12.00, 35.00, 6, 18, '少量笔记', '九成新', 0, 1, 0),
    (@s1, '数据结构教材', '图书', '24x17 cm', 22.00, 69.00, 3, 9, '重点章节有标注', '八成新', 1, 1, 0),
    (@s1, '考研政治全套笔记', '图书', 'A4 装订', 28.00, 88.00, 5, 40, '手写整理，共三册', '七成新', 1, 1, 0),
    (@s1, '宿舍小书架', '生活用品', '60x30x90 cm', 25.00, 60.00, 2, 6, '可拆装，自提', '九成新', 1, 1, 0),
    (@s1, '折叠收纳箱', '生活用品', '40x30x25 cm', 9.90, 29.00, 10, 22, '全新未拆封', '全新', 0, 1, 0),
    (@s1, '护眼台灯', '生活用品', '高 45 cm', 30.00, 79.00, 2, 5, '三档调光，功能正常', '九成新', 0, 1, 0),
    (@s2, '无线鼠标', '数码', '10x6 cm', 20.00, 49.00, 6, 14, '含接收器，按键正常', '九成新', 0, 1, 0),
    (@s2, '机械键盘 87 键', '数码', '36x14 cm', 89.00, 199.00, 3, 8, '青轴，手感好', '八成新', 1, 1, 0),
    (@s2, '入耳式耳机', '数码', '1.2 米线', 35.00, 89.00, 4, 12, '音质正常，附收纳盒', '九成新', 0, 1, 0),
    (@s2, '笔记本电脑支架', '数码', '26x22 cm', 18.00, 39.00, 8, 20, '铝合金，全新', '全新', 0, 1, 0),
    (@s2, '篮球 7 号', '运动', '标准 7 号', 45.00, 99.00, 3, 7, '室内用过几次', '八成新', 1, 1, 0),
    (@s2, '尤尼克斯羽毛球拍', '运动', '标准拍长', 38.00, 80.00, 4, 9, '拍线完好，附拍包', '九成新', 0, 1, 0),
    (@s2, '瑜伽垫', '运动', '183x61 cm', 22.00, 50.00, 6, 4, '加厚防滑，全新', '全新', 0, 1, 0);

INSERT INTO product_image (product_id, url)
SELECT p.id, x.url FROM `product` p JOIN (
    SELECT '大学英语四级真题' AS name, '/img/CET-4.png' AS url
    UNION ALL SELECT '线性代数辅导讲义', '/img/LinerAlgebra.png'
    UNION ALL SELECT '数据结构教材', '/img/DataStructure.png'
    UNION ALL SELECT '考研政治全套笔记', '/img/politics.png'
    UNION ALL SELECT '宿舍小书架', '/img/bookshelf.png'
    UNION ALL SELECT '折叠收纳箱', '/img/StorageBox.png'
    UNION ALL SELECT '护眼台灯', '/img/Eye-careLamp.png'
    UNION ALL SELECT '无线鼠标', '/img/WirelessMouse.png'
    UNION ALL SELECT '机械键盘 87 键', '/img/MechanicalKeyboard.png'
    UNION ALL SELECT '入耳式耳机', '/img/headphones.png'
    UNION ALL SELECT '笔记本电脑支架', '/img/stand.png'
    UNION ALL SELECT '篮球 7 号', '/img/basketball.png'
    UNION ALL SELECT '尤尼克斯羽毛球拍', '/img/Yonex.png'
    UNION ALL SELECT '瑜伽垫', '/img/yoga.png'
) x ON x.name = p.name WHERE p.seller_id IN (@s1, @s2);

