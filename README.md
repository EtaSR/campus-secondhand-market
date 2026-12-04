# 校园二手商品交易平台

基于 Spring Boot、Vue、MyBatis Plus 和 MySQL 实现的校园二手商品交易平台，为课程软件开发实践的实验项目。

技术栈仅包含以下内容，未使用其他框架：
- 后端：Java、Spring Boot 2.7、MyBatis Plus 3.5、MySQL 8
- 前端：Vue 2、Vue Router、Axios、HTML、CSS、JavaScript

## 功能说明

必选功能：
1. 用户注册登录，注册需图片验证码，注册后待管理员审核
2. 普通用户与商家分开注册，商家需上传营业执照与身份证，商家有等级
3. 角色区分，普通用户浏览购买，商家发布下架商品，管理员审核管理用户
4. 商家发布商品，支持多张图片、价格、原价、数量、成色、议价标记，发布后审核
5. 商品浏览、按名称搜索、按价格销量好评率排序
6. 店铺维度展示商品、库存、销量、好评率与服务态度分
7. 购物车，支持多商家商品暂存与一键下单
8. 下单自动扣款，货款进入系统中间账户托管，确认收货后结算给卖家并收取等级对应手续费
9. 确认收货后超过 7 天未确认自动确认，买家收货后获得积分
10. 积分功能，1 元消费积 1 分，每 100 分抵 1 元
11. 确认收货后 24 小时内可申请退货，商家审核后退款回补库存
12. 买家评价，文字加五星评分，包含商品评分与卖家服务态度评分
13. 管理员充值、审核注册、审核商品、管理用户、设置商家等级

可选功能：
1. 首页轮播图，管理员设置推荐位商品
2. 限时封禁与店铺整体下架
3. 拉黑功能，商家拉黑买家后其不能在该店铺购买，平台拉黑后全平台不能购买

## 环境要求

- JDK 8 或 11
- Maven 3.6 以上
- MySQL 8.0

## 运行步骤

1. 创建数据库并导入初始数据（默认库名为 campus_market）

   ```
   mysql -u root -p < sql/init.sql
   ```

   > 如需把库名改成其他名称，请同时修改 sql/init.sql 的建库语句和下文的数据库连接配置，两者必须一致。

2. 配置数据库连接。推荐使用环境变量或本地配置文件，不要把真实密码写进会被提交的 application.yml：

   - 方式一：设置环境变量 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`
   - 方式二：在项目根目录新建 `application-local.yml`（已在 .gitignore 中忽略），填写：

     ```yaml
     spring:
       datasource:
         url: jdbc:mysql://localhost:3306/campus_market?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
         username: root
         password: 你的数据库密码
     ```

   上传目录默认是项目运行目录下的 `upload/`，一般无需修改；如需更改，通过 `UPLOAD_DIR` 环境变量或 `application-local.yml` 中的 `upload.dir` 覆盖。

3. 启动后端，同时会提供前端页面

   ```
   mvn spring-boot:run
   ```

4. 浏览器访问 http://localhost:8080

## 初始账号

以下账号仅用于本地演示，密码为明文 `123456`，正式使用前请务必修改或删除。

| 账号     | 密码   | 角色   |
|----------|--------|--------|
| admin    | 123456 | 管理员 |
| merchant | 123456 | 商家   |
| user     | 123456 | 普通用户 |

演示流程建议：先用 admin 登录查看审核与充值功能，再用 merchant 发布商品，用 user 浏览购买。

## 安全说明

- 本项目为课程演示项目，用户密码以明文形式存储与比对，仅用于教学演示，禁止直接用于生产环境。正式部署时应改用 BCrypt 等加盐哈希方案。
- 请勿向仓库提交真实的数据库密码、API Key、Token、私钥、银行卡号、手机号、身份证信息或包含个人信息的绝对路径。
- 如果曾误提交过真实凭据，建议立即修改对应密码，并清理 Git 历史后重新提交（仅删除文件并不能从历史提交中抹除凭据）。

## 项目结构

```
campus-secondhand-market
├── sql/init.sql                  数据库初始化脚本
├── src/main/java/com/campus/market
│   ├── MarketApplication.java    启动类
│   ├── config                    配置类，分页插件、拦截器与静态资源映射
│   ├── common                    统一返回、业务异常、全局异常处理、常量
│   ├── controller                控制器层
│   ├── dto                       请求参数对象
│   ├── entity                    实体类
│   ├── interceptor               登录拦截器
│   ├── mapper                    数据访问层
│   ├── service                   业务逻辑层
│   └── util                      验证码与上传工具
└── src/main/resources
    ├── application.yml           配置文件
    └── static                    Vue 前端页面
        ├── css                    样式
        ├── js                     页面组件
        └── vendor                 Vue、Vue Router、Axios 本地库文件
```

## 分层说明

- Controller 层接收与校验请求，调用 Service 并返回统一结构 Result
- Service 层实现业务逻辑，订单扣款、结算、退货等关键方法使用事务
- Mapper 层继承 MyBatis Plus 的 BaseMapper，复杂搜索使用注解 SQL
- 前后端通过 RESTful 接口交互，前端由 hash 路由组织页面
