/**
 * 购物车、订单、评价、发布商品、个人中心视图
 */
var CartView = {
    template: '\
    <div>\
        <div class="page-title">我的购物车</div>\
        <div class="card" v-if="items.length">\
            <table class="table">\
                <tr><th>选择</th><th>商品</th><th>单价</th><th>数量</th><th>小计</th><th>店铺</th><th>操作</th></tr>\
                <tr v-for="it in items">\
                    <td><input type="checkbox" v-model="it.checked"></td>\
                    <td><img :src="it.image || \'\'"><span style="margin-left:8px">{{ it.name }}</span></td>\
                    <td>￥{{ fmtMoney(it.price) }}</td>\
                    <td><input class="inline-input" type="number" min="1" v-model.number="it.quantity" @change="changeQty(it)"></td>\
                    <td>￥{{ fmtMoney(it.price * it.quantity) }}</td>\
                    <td>{{ it.shopName }}</td>\
                    <td><button class="btn btn-plain btn-sm" @click="remove(it)">删除</button></td>\
                </tr>\
            </table>\
            <div style="margin-top:16px">\
                <label style="margin-right:16px"><input type="checkbox" v-model="usePoints"> 使用积分抵扣，每 100 积分抵 1 元，当前积分 {{ user ? user.points : 0 }}</label>\
                <button class="btn" @click="checkout">一键下单</button>\
            </div>\
        </div>\
        <div class="card empty" v-else>购物车是空的，去首页逛逛吧</div>\
    </div>',
    data: function () {
        return { items: [], usePoints: false };
    },
    computed: {
        user: function () { return this.$root.user; }
    },
    created: function () {
        this.load();
    },
    methods: {
        fmtMoney: fmtMoney,
        load: function () {
            var self = this;
            API.get('/cart').then(function (list) {
                list.forEach(function (it) { it.checked = true; });
                self.items = list;
            });
        },
        changeQty: function (it) {
            if (!it.quantity || it.quantity < 1) it.quantity = 1;
            API.put('/cart/' + it.cartId, { quantity: it.quantity });
        },
        remove: function (it) {
            var self = this;
            API.del('/cart/' + it.cartId).then(function () { self.load(); });
        },
        checkout: function () {
            var checked = this.items.filter(function (it) { return it.checked && it.onSale; });
            if (!checked.length) {
                toast('请选择在售的商品');
                return;
            }
            var cartIds = checked.map(function (it) { return it.cartId; });
            var self = this;
            API.post('/orders', { cartIds: cartIds, usePoints: this.usePoints }).then(function (data) {
                toast('下单成功，共 ' + data.orders.length + ' 个订单，实付 ' + fmtMoney(data.payAmount) + ' 元', 'success');
                self.$root.refreshUser();
                self.$router.push('/orders');
            });
        }
    }
};

var OrdersView = {
    template: '\
    <div>\
        <div class="page-title">订单管理</div>\
        <div class="admin-tabs">\
            <span :class="{active: tab === \'buyer\'}" @click="tab = \'buyer\'; load()">我买到的</span>\
            <span :class="{active: tab === \'seller\'}" v-if="isMerchant" @click="tab = \'seller\'; load()">我卖出的</span>\
        </div>\
        <div style="margin:10px 0;display:flex;align-items:center;gap:8px">\
            <span style="color:#666;font-size:14px">订单状态：</span>\
            <select v-model="statusFilter" style="padding:6px 10px;border:1px solid #ddd;border-radius:4px">\
                <option value="">全部</option>\
                <option value="4">待发货</option>\
                <option value="0">待收货</option>\
                <option value="1">已完成</option>\
                <option value="returning">退货中</option>\
            </select>\
            <span style="color:#999;font-size:12px">共 {{ filteredOrders.length }} 笔</span>\
        </div>\
        <div class="card" v-for="o in filteredOrders">\
            <div style="display:flex;justify-content:space-between;align-items:center">\
                <div>订单号 {{ o.orderNo }}　<span class="tag">{{ statusText(o.status) }}</span>\
                　<span class="tag" v-if="o.pointsAmount > 0">积分抵扣 ￥{{ fmtMoney(o.pointsAmount) }}</span></div>\
                <div style="color:#d4380d">￥{{ fmtMoney(o.payAmount) }}</div>\
            </div>\
            <div style="color:#888;margin:8px 0">{{ tab === \'buyer\' ? o.shopName : o.buyerName }}<span v-if="tab === \'seller\'">（好评率 {{ o.buyerGoodRate }}）</span>　{{ o.createTime }}</div>\
            <div v-for="it in o.items" style="display:flex;align-items:center;gap:10px;padding:6px 0">\
                <img :src="it.image || \'\'" style="width:48px;height:48px;object-fit:cover;border-radius:4px">\
                <span style="flex:1">{{ it.productName }} x {{ it.quantity }}</span>\
                <span>￥{{ fmtMoney(it.price) }}</span>\
            </div>\
            <div style="margin-top:10px" v-if="tab === \'buyer\'">\
                <button class="btn btn-sm" v-if="o.status === 0" @click="confirm(o)">确认收货</button>\
                <button class="btn btn-plain btn-sm" v-if="o.status === 1 && !o.reviewed" @click="openReview(o)">评价</button>\
                <button class="btn btn-danger btn-sm" v-if="o.status === 1 && canReturn(o)" @click="applyReturn(o)">申请退货</button>\
                <span style="color:#999;font-size:12px" v-if="o.status === 4">等待商家发货</span>\
                <span style="color:#999;font-size:12px" v-if="o.status === 0 && o.autoConfirmTime">系统将在 {{ o.autoConfirmTime }} 前未确认时自动确认收货</span>\
            </div>\
            <div style="margin-top:10px" v-if="tab === \'seller\'">\
                <button class="btn btn-sm" v-if="o.status === 4" @click="ship(o)">立即发货</button>\
                <button class="btn btn-sm" v-if="o.status === 2" @click="handleReturn(o, true)">同意退货</button>\
                <button class="btn btn-danger btn-sm" v-if="o.status === 2" @click="handleReturn(o, false)">拒绝退货</button>\
                <button class="btn btn-plain btn-sm" v-if="o.status !== 2" :disabled="isBlocked(o.buyerId)" @click="blackBuyer(o)">{{ isBlocked(o.buyerId) ? \'已拉黑该买家\' : \'拉黑该买家\' }}</button>\
                <button class="btn btn-plain btn-sm" v-if="(o.status === 1 || o.status === 3) && !o.buyerReviewed" @click="openBuyerReview(o)">评价买家</button>\
                <span v-if="o.buyerReviewed" class="tag" style="margin-left:6px">已评价买家</span>\
            </div>\
        </div>\
        <div class="empty" v-if="!filteredOrders.length">暂无订单</div>\
        <div class="card" v-if="reviewOrder">\
            <div class="section-title">评价订单 {{ reviewOrder.orderNo }}</div>\
            <div class="form-item">\
                <label>商品评分</label>\
                <div class="star-rating">\
                    <span v-for="i in 5" :key="i" class="star" :class="{ filled: i <= reviewForm.productRating }" @click="reviewForm.productRating = i">{{ i <= reviewForm.productRating ? \'★\' : \'☆\' }}</span>\
                    <span class="star-tip">{{ reviewForm.productRating }} 星</span>\
                </div>\
            </div>\
            <div class="form-item">\
                <label>卖家服务态度评分</label>\
                <div class="star-rating">\
                    <span v-for="i in 5" :key="i" class="star" :class="{ filled: i <= reviewForm.serviceRating }" @click="reviewForm.serviceRating = i">{{ i <= reviewForm.serviceRating ? \'★\' : \'☆\' }}</span>\
                    <span class="star-tip">{{ reviewForm.serviceRating }} 星</span>\
                </div>\
            </div>\
            <div class="form-item"><label>评价内容</label><textarea v-model="reviewForm.content" rows="4" placeholder="说说商品的成色、卖家的服务等"></textarea></div>\
            <div class="form-item">\
                <label>评价图片（可选）</label>\
                <div class="upload-area">\
                    <div class="img-box" v-if="reviewForm.imgUrl">\
                        <img :src="reviewForm.imgUrl">\
                        <span class="del" @click="reviewForm.imgUrl = \'\'">x</span>\
                    </div>\
                    <div class="upload-btn" v-else @click="$refs.reviewFile.click()">+</div>\
                    <input type="file" ref="reviewFile" accept="image/*" style="display:none" @change="uploadReviewImg">\
                </div>\
            </div>\
            <button class="btn" @click="submitReview">提交评价</button>\
            <button class="btn btn-plain" @click="reviewOrder = null">取消</button>\
        </div>\
        <div class="card" v-if="buyerReviewOrder">\
            <div class="section-title">评价买家 {{ buyerReviewOrder.buyerName }}</div>\
            <div class="form-item">\
                <label>买家评分</label>\
                <div class="star-rating">\
                    <span v-for="i in 5" :key="i" class="star" :class="{ filled: i <= buyerReviewForm.rating }" @click="buyerReviewForm.rating = i">{{ i <= buyerReviewForm.rating ? \'★\' : \'☆\' }}</span>\
                    <span class="star-tip">{{ buyerReviewForm.rating }} 星</span>\
                </div>\
            </div>\
            <div class="form-item"><label>评价内容</label><textarea v-model="buyerReviewForm.content" rows="3" placeholder="如 交易爽快、沟通顺畅，可不填"></textarea></div>\
            <button class="btn" @click="submitBuyerReview">提交评价</button>\
            <button class="btn btn-plain" @click="buyerReviewOrder = null">取消</button>\
        </div>\
    </div>',
    data: function () {
        return {
            tab: 'buyer', orders: [], blockedIds: {}, statusFilter: '',
            reviewOrder: null,
            reviewForm: { productRating: 5, serviceRating: 5, content: '', imgUrl: '' },
            buyerReviewOrder: null,
            buyerReviewForm: { rating: 5, content: '' }
        };
    },
    computed: {
        // 只有商家才能卖出商品，普通买家不展示"我卖出的"
        isMerchant: function () {
            return !!(this.$root.user && this.$root.user.role === 1);
        },
        // 按状态下拉筛选订单，退货中含申请中与已退货
        filteredOrders: function () {
            var f = this.statusFilter;
            if (!f) return this.orders;
            if (f === 'returning') {
                return this.orders.filter(function (o) { return o.status === 2 || o.status === 3; });
            }
            return this.orders.filter(function (o) { return String(o.status) === f; });
        }
    },
    created: function () {
        this.load();
    },
    methods: {
        fmtMoney: fmtMoney,
        statusText: orderStatusText,
        load: function () {
            var self = this;
            API.get('/orders', { role: this.tab }).then(function (list) { self.orders = list; });
            if (this.tab === 'seller') {
                this.loadBlacklist();
            }
        },
        // 加载当前商家的黑名单，用于在订单里标记已拉黑的买家
        loadBlacklist: function () {
            var self = this;
            API.get('/merchant/blacklist').then(function (list) {
                var map = {};
                list.forEach(function (b) { map[b.blockedUserId] = true; });
                self.blockedIds = map;
            });
        },
        isBlocked: function (buyerId) {
            return !!this.blockedIds[buyerId];
        },
        canReturn: function (o) {
            if (!o.confirmTime) return false;
            return new Date(o.confirmTime).getTime() + 24 * 3600 * 1000 > Date.now();
        },
        // 商家发货，订单进入待收货，买家才能确认收货
        ship: function (o) {
            var self = this;
            if (!confirm('确认已发货？发货后买家确认收货即结算货款')) return;
            API.post('/orders/' + o.id + '/ship').then(function () {
                toast('发货成功，等待买家确认收货', 'success');
                self.load();
            });
        },
        confirm: function (o) {
            var self = this;
            if (!confirm('确认已收到货？确认后货款将结算给卖家')) return;
            API.post('/orders/' + o.id + '/confirm').then(function () {
                self.load();
                self.$root.refreshUser();
            });
        },
        applyReturn: function (o) {
            var self = this;
            if (!confirm('确定申请退货？')) return;
            API.post('/orders/' + o.id + '/return').then(function () { self.load(); });
        },
        handleReturn: function (o, agree) {
            var self = this;
            API.post('/orders/' + o.id + '/return/handle', { agree: agree }).then(function () { self.load(); });
        },
        blackBuyer: function (o) {
            var self = this;
            if (!confirm('拉黑后该买家不能在您的店铺购买商品')) return;
            API.post('/merchant/blacklist/' + o.buyerId).then(function () {
                toast('已拉黑该买家', 'success');
                // 刷新黑名单，当前买家在所有订单里的拉黑按钮都会同步变为已拉黑
                self.loadBlacklist();
            });
        },
        openReview: function (o) {
            this.reviewOrder = o;
            this.reviewForm = { productRating: 5, serviceRating: 5, content: '', imgUrl: '' };
        },
        // 商家评价买家
        openBuyerReview: function (o) {
            this.buyerReviewOrder = o;
            this.buyerReviewForm = { rating: 5, content: '' };
        },
        submitBuyerReview: function () {
            var self = this;
            var data = {
                orderId: this.buyerReviewOrder.id,
                rating: this.buyerReviewForm.rating,
                content: this.buyerReviewForm.content
            };
            API.post('/orders/buyer-review', data).then(function () {
                toast('评价成功', 'success');
                self.buyerReviewOrder = null;
                self.load();
            });
        },
        // 上传评价图片，复用你项目的上传接口
        uploadReviewImg: function (e) {
            var self = this;
            var file = e.target.files[0];
            if (!file) return;
            API.upload(file).then(function (data) {
                self.reviewForm.imgUrl = data.url;
            });
            e.target.value = '';
        },
        submitReview: function () {
            var self = this;
            this.reviewForm.orderId = this.reviewOrder.id;
            API.post('/orders/review', this.reviewForm).then(function () {
                toast('评价成功', 'success');
                self.reviewOrder = null;
                self.load();
            });
        }
    }
};

var PublishView = {
    template: '\
    <div>\
        <div class="page-title">商品管理</div>\
        <div class="card">\
            <div class="section-title">{{ mode === "onShelf" ? "重新上架商品（可修改信息）" : "发布新商品" }}</div>\
            <div style="display:flex;gap:24px">\
                <div style="flex:1">\
                    <div class="form-item"><label>商品名称</label><input v-model="form.name"></div>\
                    <div class="form-item"><label>分类</label>\
                        <input v-model="form.category" placeholder="如 图书、数码、生活用品"></div>\
                    <div class="form-item"><label>尺寸大小</label>\
                        <input v-model="form.size" placeholder="如 30*20*10 cm，可不填"></div>\
                    <div style="display:flex;gap:12px">\
                        <div class="form-item" style="flex:1"><label>价格 元</label><input type="number" step="0.01" v-model.number="form.price"></div>\
                        <div class="form-item" style="flex:1"><label>原价 元 可不填</label><input type="number" step="0.01" v-model.number="form.originalPrice"></div>\
                    </div>\
                    <div style="display:flex;gap:12px">\
                        <div class="form-item" style="flex:1"><label>数量</label><input type="number" min="1" v-model.number="form.stock"></div>\
                        <div class="form-item" style="flex:1"><label>成色</label>\
                            <select v-model="form.condition">\
                                <option>全新</option><option>九成新</option><option>八成新</option>\
                                <option>七成新</option><option>六成新及以下</option>\
                            </select>\
                        </div>\
                    </div>\
                    <div class="form-item"><label>是否允许议价</label>\
                        <select v-model.number="form.negotiable">\
                            <option :value="1">允许</option><option :value="0">不允许</option>\
                        </select>\
                    </div>\
                    <div class="form-item"><label>使用说明</label><textarea v-model="form.description"></textarea></div>\
                </div>\
                <div style="width:280px">\
                    <div class="form-item">\
                        <label>商品图片，可上传多张，第一张为封面</label>\
                        <div class="upload-area">\
                            <div class="img-box" v-for="(img, i) in form.images">\
                                <img :src="img">\
                                <span class="del" @click="form.images.splice(i, 1)">x</span>\
                            </div>\
                            <div class="upload-btn" @click="$refs.file.click()">+</div>\
                            <input type="file" ref="file" style="display:none" @change="upload">\
                        </div>\
                    </div>\
                    <button class="btn" style="margin-top:12px" @click="submit">{{ mode === "onShelf" ? "提交上架审核" : "提交审核" }}</button>\
                    <div class="empty" style="padding:10px 0">发布后需要管理员审核通过才会上架</div>\
                </div>\
            </div>\
        </div>\
        <div class="card">\
            <div class="section-title">我的商品</div>\
            <table class="table" v-if="myList.length">\
                <tr><th>商品</th><th>价格</th><th>库存</th><th>销量</th><th>状态</th><th>轮播位</th><th>操作</th></tr>\
                <tr v-for="p in myList">\
                    <td><img :src="p.image || \'\'"><span style="margin-left:8px">{{ p.name }}</span></td>\
                    <td>￥{{ fmtMoney(p.price) }}</td>\
                    <td>{{ p.stock }}</td>\
                    <td>{{ p.sold }}</td>\
                    <td>{{ pStatusText(p.status) }}</td>\
                    <td>{{ p.banner === 1 ? \'推荐位\' : \'\' }}</td>\
                    <td>\
                        <button class="btn btn-plain btn-sm" v-if="p.status === 1" @click="offShelf(p)">下架</button>\
                        <button class="btn btn-plain btn-sm" v-if="p.status === 2" @click="openOnShelfEdit(p)">上架</button>\
                    </td>\
                </tr>\
            </table>\
            <div class="empty" v-else>还没有发布过商品</div>\
        </div>\
        <div class="card">\
            <div class="section-title">我的黑名单</div>\
            <table class="table" v-if="blacklist.length">\
                <tr><th>被拉黑用户</th><th>时间</th><th>操作</th></tr>\
                <tr v-for="b in blacklist">\
                    <td>{{ b.blockedName }}</td><td>{{ b.createTime }}</td>\
                    <td><button class="btn btn-plain btn-sm" @click="unblack(b)">移出</button></td>\
                </tr>\
            </table>\
            <div class="empty" v-else>暂无拉黑记录</div>\
        </div>\
    </div>',
    data: function () {
        return {
            form: {
                name: '', category: '', size: '', price: null, originalPrice: null, stock: 1,
                condition: '九成新', negotiable: 0, description: '', images: []
            },
            myList: [], blacklist: [],
            currentProductId: null,
            mode: "add"
        };
    },
    created: function () {
        this.load();
    },
    methods: {
        fmtMoney: fmtMoney,
        pStatusText: productStatusText,
        load: function () {
            var self = this;
            API.get('/products/my').then(function (list) { self.myList = list; });
            if (this.$root.user && this.$root.user.role === 1) {
                API.get('/merchant/blacklist').then(function (list) { self.blacklist = list; });
            }
        },
        upload: function (e) {
            var self = this;
            var file = e.target.files[0];
            if (!file) return;
            API.upload(file).then(function (data) {
                self.form.images.push(data.url);
            });
            e.target.value = '';
        },
        submit: function () {
            var self = this;
            if(this.mode === "add"){
                // 新增发布
                API.post('/products/publish', this.form).then(function () {
                    toast('发布成功，等待管理员审核', 'success');
                    self.resetForm();
                    self.load();
                });
            }else if(this.mode === "onShelf"){
                // 重新上架
                API.post('/products/' + self.currentProductId + '/onShelf', self.form).then(function () {
                    toast('提交重新上架请求成功，等待管理员审核', 'success');
                    self.resetForm();
                    self.load();
                });
            }
        },
        resetForm: function(){
            this.form = {
                name: '', category: '', size: '', price: null, originalPrice: null, stock: 1,
                condition: '九成新', negotiable: 0, description: '', images: []
            };
            this.currentProductId = null;
            this.mode = "add";
        },
        openOnShelfEdit: function (p) {
            var self = this;
            // 先单独请求商品详情，拿到完整images
            API.get('/products/' + p.id).then(function(detail){
                self.form = JSON.parse(JSON.stringify(detail));
                self.currentProductId = p.id;
                self.mode = "onShelf";
                window.scrollTo({top:0, behavior:'smooth'});
            })
        },
        offShelf: function (p) {
            var self = this;
            if (!confirm('确定下架该商品？')) return;
            API.post('/products/' + p.id + '/offShelf').then(function () { self.load(); });
        },
        unblack: function (b) {
            var self = this;
            API.del('/merchant/blacklist/' + b.blockedUserId).then(function () { self.load(); });
        }
    }
};

var MeView = {
    template: '\
    <div v-if="user">\
        <div class="page-title">个人中心</div>\
        <div class="card">\
            <div class="section-title">基本信息</div>\
            <div style="display:flex;gap:24px">\
                <div style="flex:1">\
                    <div class="form-item"><label>用户名</label><input :value="user.username" disabled></div>\
                    <div class="form-item"><label>姓名</label><input v-model="profile.realName"></div>\
                    <div class="form-item"><label>手机号</label><input v-model="profile.phone"></div>\
                    <div class="form-item"><label>邮箱</label><input v-model="profile.email"></div>\
                    <div class="form-item"><label>城市</label><input v-model="profile.city"></div>\
                    <div class="form-item" v-if="user.role === 1"><label>店铺名称</label><input v-model="profile.shopName"></div>\
                    <button class="btn" @click="save">保存修改</button>\
                </div>\
                <div style="width:280px">\
                    <div class="stat-grid" style="grid-template-columns:1fr">\
                        <div class="stat-item">\
                            <div class="num">￥{{ fmtMoney(user.balance) }}</div>\
                            <div class="label">钱包余额</div>\
                        </div>\
                        <div class="stat-item">\
                            <div class="num" style="color:#fa8c16">{{ user.points }}</div>\
                            <div class="label">积分，每 100 分抵 1 元</div>\
                        </div>\
                        <div class="stat-item" v-if="user.role === 1">\
                            <div class="num">{{ user.level }} 级</div>\
                            <div class="label">商家等级</div>\
                        </div>\
                    </div>\
                </div>\
            </div>\
        </div>\
        <div class="card">\
            <div class="section-title">钱包流水</div>\
            <table class="table" v-if="logs.length">\
                <tr><th>时间</th><th>类型</th><th>金额</th><th>余额</th><th>备注</th></tr>\
                <tr v-for="l in logs">\
                    <td>{{ l.createTime }}</td>\
                    <td>{{ logText(l.type) }}</td>\
                    <td :style="{color: l.amount >= 0 ? \'#389e0d\' : \'#d4380d\'}">{{ l.amount >= 0 ? \'+\' : \'\' }}￥{{ fmtMoney(l.amount) }}</td>\
                    <td>￥{{ fmtMoney(l.balanceAfter) }}</td>\
                    <td>{{ l.remark }}</td>\
                </tr>\
            </table>\
            <div class="empty" v-else>暂无流水记录</div>\
        </div>\
    </div>',
    data: function () {
        return { profile: {}, logs: [] };
    },
    computed: {
        user: function () { return this.$root.user; }
    },
    created: function () {
        this.load();
    },
    methods: {
        fmtMoney: fmtMoney,
        load: function () {
            var self = this;
            API.get('/users/profile').then(function (p) {
                self.profile = {
                    realName: p.realName, phone: p.phone,
                    email: p.email, city: p.city, shopName: p.shopName
                };
            });
            API.get('/users/wallet').then(function (list) { self.logs = list; });
        },
        logText: function (t) {
            var map = { 1: '充值', 2: '消费', 3: '结算入账', 4: '退款', 5: '手续费' };
            return map[t] || '其他';
        },
        save: function () {
            var self = this;
            API.put('/users/profile', this.profile).then(function () {
                toast('保存成功', 'success');
                self.$root.refreshUser();
            });
        }
    }
};
