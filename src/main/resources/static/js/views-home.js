/**
 * 首页、商品详情、店铺页视图
 */
var HomeView = {
    template: '\
    <div>\
        <div class="banner" v-if="banners.length">\
            <img :src="banners[idx].image" @click="go(banners[idx].id)">\
            <div class="banner-title">\
                <div style="font-size:18px">{{ banners[idx].name }}</div>\
                <div style="color:#fa8c16;font-size:16px">￥{{ fmtMoney(banners[idx].price) }}</div>\
            </div>\
            <span class="banner-arrow left" @click="prev">&lt;</span>\
            <span class="banner-arrow right" @click="next">&gt;</span>\
        </div>\
        <div class="search-bar">\
            <input v-model="keyword" placeholder="按商品名称搜索" @keyup.enter="doSearch">\
            <select v-model="category" @change="doSearch">\
                <option value="">全部分类</option>\
                <option v-for="c in categories" :value="c">{{ c }}</option>\
            </select>\
            <select v-model="sort" @change="doSearch">\
                <option value="new">最新发布</option>\
                <option value="priceAsc">价格从低到高</option>\
                <option value="priceDesc">价格从高到低</option>\
                <option value="sold">销量优先</option>\
                <option value="rating">好评率优先</option>\
            </select>\
            <button class="btn" @click="doSearch">搜索</button>\
        </div>\
        <div class="product-grid" v-if="products.length">\
            <div class="product-card" v-for="p in products" :key="p.id" @click="go(p.id)">\
                <img :src="p.image || \'\'">\
                <div class="p-body">\
                    <div class="p-name">{{ p.name }}</div>\
                    <div class="p-price">￥{{ fmtMoney(p.price) }}</div>\
                    <div class="p-meta">\
                        <span>{{ p.condition }}</span>\
                        <span>已售 {{ p.sold }}</span>\
                    </div>\
                    <div class="p-meta"><span class="tag">{{ p.shopName || \'个人卖家\' }}</span></div>\
                </div>\
            </div>\
        </div>\
        <div class="empty" v-else>没有找到符合条件的商品</div>\
        <div class="pager">\
            <button class="btn btn-plain btn-sm" :disabled="page <= 1" @click="page--; load()">上一页</button>\
            <span>第 {{ page }} 页 / 共 {{ totalPage }} 页</span>\
            <button class="btn btn-plain btn-sm" :disabled="page >= totalPage" @click="page++; load()">下一页</button>\
        </div>\
    </div>',
    data: function () {
        return {
            banners: [], idx: 0, timer: null,
            keyword: '', category: '', sort: 'new',
            products: [], page: 1, size: 12, total: 0,
            categories: []
        };
    },
    computed: {
        totalPage: function () {
            return Math.max(1, Math.ceil(this.total / this.size));
        }
    },
    created: function () {
        this.load();
        this.loadBanner();
        this.loadCategories();
        // 轮播图每 4 秒切换一次
        var self = this;
        this.timer = setInterval(function () {
            if (self.banners.length > 1) {
                self.idx = (self.idx + 1) % self.banners.length;
            }
        }, 4000);
    },
    beforeDestroy: function () {
        if (this.timer) clearInterval(this.timer);
    },
    methods: {
        fmtMoney: fmtMoney,
        load: function () {
            var self = this;
            API.get('/products/list', {
                keyword: this.keyword || null,
                category: this.category || null,
                sort: this.sort, page: this.page, size: this.size
            }).then(function (pageData) {
                self.products = pageData.records;
                self.total = pageData.total;
            });
        },
        loadBanner: function () {
            var self = this;
            API.get('/products/banner').then(function (list) { self.banners = list; });
        },
        loadCategories: function () {
            var self = this;
            API.get('/products/categories').then(function (list) { self.categories = list; });
        },
        doSearch: function () {
            this.page = 1;
            this.load();
        },
        prev: function () {
            if (this.banners.length > 1) {
                this.idx = (this.idx - 1 + this.banners.length) % this.banners.length;
            }
        },
        next: function () {
            if (this.banners.length > 1) {
                this.idx = (this.idx + 1) % this.banners.length;
            }
        },
        go: function (id) {
            this.$router.push('/product/' + id);
        }
    }
};

var ProductView = {
    template: '\
    <div v-if="p">\
        <div class="card detail-wrap">\
            <div class="detail-imgs">\
                <img class="main-img" :src="p.images[imgIdx] || \'\'">\
                <div class="thumb-row">\
                    <img v-for="(img, i) in p.images" :src="img" :class="{active: i === imgIdx}" @click="imgIdx = i">\
                </div>\
            </div>\
            <div class="detail-info">\
                <h2>{{ p.name }}</h2>\
                <div class="price-row">￥{{ fmtMoney(p.price) }}\
                    <span v-if="p.originalPrice" style="font-size:14px;color:#999;text-decoration:line-through;margin-left:10px">￥{{ fmtMoney(p.originalPrice) }}</span>\
                </div>\
                <div class="meta-row">分类：{{ p.category || \'未分类\' }}\
                    <span v-if="p.size" style="margin-left:12px">尺寸：{{ p.size }}</span>\
                </div>\
                <div class="meta-row">成色：{{ p.condition || \'未标注\' }}\
                    <span v-if="p.negotiable === 1" class="tag" style="margin-left:10px">可议价</span>\
                </div>\
                <div class="meta-row">库存：{{ p.stock }}　已售：{{ p.sold }}</div>\
                <div class="meta-row">卖家：<router-link :to="\'/shop/\' + p.sellerId">{{ p.shopName }}</router-link>\
                    <span class="tag" v-if="p.level">{{ p.level }}级商家</span>\
                    <span class="tag" v-if="p.goodRate">好评率 {{ p.goodRate }}</span>\
                </div>\
                <div class="meta-row quantity-row" style="margin-top:16px">\
                     购买数量 <input type="number" min="1" :max="p.stock" v-model.number="quantity">\
                </div>\
                <div style="margin:8px 0;">\
                    <label :style="{color: ($root.user && $root.user.points >= 100) ? \'#333\' : \'#999\'}"><input type="checkbox" v-model="usePoints" :disabled="$root.user && $root.user.points < 100"> 使用积分抵扣，每 100 积分抵 1 元，当前积分 {{ $root.user ? $root.user.points : 0 }}</label>\
                </div>\
                <div style="margin-top:16px" v-if="p.stock > 0">\
                    <button class="btn" @click="buyNow">立即购买</button>\
                    <button class="btn btn-plain" @click="addCart">加入购物车</button>\
                </div>\
                <div class="empty" v-else>该商品已售罄，无法购买</div>\
            </div>\
        </div>\
        <div class="card">\
            <div class="section-title">商品介绍</div>\
            <div style="white-space:pre-wrap;color:#555">{{ p.description || \'卖家未填写介绍\' }}</div>\
        </div>\
        <div class="card">\
            <div class="section-title">买家评价 {{ reviews.length }} 条</div>\
            <div v-if="reviews.length">\
                <div class="review-item" v-for="r in reviews">\
                    <div><span class="stars">{{ stars(r.productRating) }}</span>\
                        <span style="color:#666">服务态度 {{ stars(r.serviceRating) }}</span></div>\
                    <div>{{ r.content }}</div>\
                    <img v-if="r.imgUrl" class="review-img" :src="r.imgUrl" @click="$root.previewImage(r.imgUrl)">\
                    <div class="r-meta">{{ r.buyerName }}　{{ r.createTime }}</div>\
                </div>\
            </div>\
            <div class="empty" v-else>暂无评价</div>\
        </div>\
    </div>',
    data: function () {
        return { p: null, imgIdx: 0, quantity: 1, reviews: [], usePoints: false };
    },
    created: function () {
        this.load();
    },
    watch: {
        '$route': function () { this.load(); }
    },
    methods: {
        fmtMoney: fmtMoney,
        load: function () {
            var self = this;
            var id = this.$route.params.id;
            API.get('/products/detail/' + id).then(function (p) {
                self.p = p;
                self.imgIdx = 0;
            });
            API.get('/reviews/product/' + id).then(function (list) { self.reviews = list; });
        },
        stars: function (n) {
            var s = '';
            for (var i = 0; i < (n || 0); i++) s += '★';
            return s;
        },
        addCart: function () {
            if (!this.$root.user) {
                this.$router.push('/login');
                return;
            }
            if (this.p.stock <= 0) {
                toast('该商品已售罄', 'error');
                return;
            }
            var self = this;
            API.post('/cart', { productId: this.p.id, quantity: this.quantity }).then(function () {
                toast('已加入购物车', 'success');
            });
        },
        buyNow: function () {
            if (!this.$root.user) {
                this.$router.push('/login');
                return;
            }
            if (this.p.stock <= 0) {
                toast('该商品已售罄', 'error');
                return;
            }
            var self = this;
            API.post('/orders', {
                productId: this.p.id,
                quantity: this.quantity,
                usePoints: this.usePoints
            }).then(function (data) {
                toast('下单成功，实付 ' + fmtMoney(data.payAmount) + ' 元');
                self.$root.refreshUser();
                self.$router.push('/orders');
            });
        }
    }
};

var ShopView = {
    template: '\
    <div v-if="info">\
        <div class="card">\
            <div class="page-title">{{ info.shop.shopName }}\
                <span class="tag">{{ info.shop.level }}级商家</span>\
            </div>\
            <div class="meta-row">好评率：{{ info.shop.goodRate }}　平均服务分：{{ info.shop.avgService }}　评价数：{{ info.shop.reviewCount }}</div>\
        </div>\
        <div class="product-grid">\
            <div class="product-card" v-for="p in info.products" @click="$router.push(\'/product/\' + p.id)">\
                <img :src="p.image || \'\'">\
                <div class="p-body">\
                    <div class="p-name">{{ p.name }}</div>\
                    <div class="p-price">￥{{ fmtMoney(p.price) }}</div>\
                    <div class="p-meta"><span>库存 {{ p.stock }}</span><span>已售 {{ p.sold }}</span></div>\
                </div>\
            </div>\
        </div>\
        <div class="empty" v-if="!info.products.length">该店铺暂无在售商品</div>\
        <div class="card">\
            <div class="section-title">店铺最新评价</div>\
            <div v-if="info.reviews && info.reviews.length">\
                <div class="review-item" v-for="r in info.reviews" :key="r.id">\
                    <div><span class="stars">{{ stars(r.productRating) }}</span>\
                        <span style="color:#666">服务态度 {{ stars(r.serviceRating) }}</span>\
                        <span style="color:#999;font-size:12px;margin-left:8px">{{ r.productName }}</span></div>\
                    <div>{{ r.content }}</div>\
                    <img v-if="r.imgUrl" class="review-img" :src="r.imgUrl" @click="$root.previewImage(r.imgUrl)">\
                    <div class="r-meta">{{ r.buyerName }}　{{ r.createTime }}</div>\
                </div>\
            </div>\
            <div class="empty" v-else>暂无评价</div>\
        </div>\
    </div>',
    data: function () {
        return { info: null };
    },
    created: function () {
        this.load();
    },
    watch: {
        '$route': function () { this.load(); }
    },
    methods: {
        fmtMoney: fmtMoney,
        stars: function (n) {
            var s = '';
            for (var i = 0; i < (n || 0); i++) s += '★';
            return s;
        },
        load: function () {
            var self = this;
            API.get('/shop/' + this.$route.params.id).then(function (info) {
                self.info = info;
            });
        }
    }
};
