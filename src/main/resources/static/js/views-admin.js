/**
 * 管理后台视图
 */
var AdminView = {
    template: '\
    <div>\
        <div class="page-title">管理后台</div>\
        <div class="card">\
            <div class="stat-grid">\
                <div class="stat-item"><div class="num">{{ stats.userCount }}</div><div class="label">注册用户</div></div>\
                <div class="stat-item"><div class="num">{{ stats.merchantCount }}</div><div class="label">商家数量</div></div>\
                <div class="stat-item"><div class="num">{{ stats.productCount }}</div><div class="label">商品总数</div></div>\
                <div class="stat-item"><div class="num">{{ stats.orderCount }}</div><div class="label">订单总数</div></div>\
                <div class="stat-item"><div class="num" style="color:#fa8c16">{{ stats.waitAuditUser }}</div><div class="label">待审核用户</div></div>\
                <div class="stat-item"><div class="num" style="color:#fa8c16">{{ stats.waitAuditProduct }}</div><div class="label">待审核商品</div></div>\
            </div>\
        </div>\
        <div class="admin-tabs">\
            <span :class="{active: tab === \'userAudit\'}" @click="switchTab(\'userAudit\')">用户审核</span>\
            <span :class="{active: tab === \'productAudit\'}" @click="switchTab(\'productAudit\')">商品审核</span>\
            <span :class="{active: tab === \'products\'}" @click="switchTab(\'products\')">商品管理</span>\
            <span :class="{active: tab === \'users\'}" @click="switchTab(\'users\')">用户管理</span>\
            <span :class="{active: tab === \'blacklist\'}" @click="switchTab(\'blacklist\')">平台黑名单</span>\
            <span :class="{active: tab === \'logs\'}" @click="switchTab(\'logs\')">操作日志</span>\
        </div>\
        <div class="card" v-if="tab === \'userAudit\'">\
            <table class="table" v-if="waitUsers.length">\
                <tr><th>用户名</th><th>姓名</th><th>角色</th><th>手机号</th><th>营业执照</th><th>身份证</th><th>操作</th></tr>\
                <tr v-for="u in waitUsers">\
                    <td>{{ u.username }}</td>\
                    <td>{{ u.realName }}</td>\
                    <td>{{ roleText(u.role) }}</td>\
                    <td>{{ u.phone }}</td>\
                    <td><img v-if="u.licenseImg" :src="u.licenseImg"><span v-else>无</span></td>\
                    <td><img v-if="u.idCardImg" :src="u.idCardImg"><span v-else>无</span></td>\
                    <td>\
                        <button class="btn btn-sm" @click="auditUser(u, true)">通过</button>\
                        <button class="btn btn-danger btn-sm" @click="auditUser(u, false)">拒绝</button>\
                    </td>\
                </tr>\
            </table>\
            <div class="empty" v-else>没有待审核的用户</div>\
        </div>\
        <div class="card" v-if="tab === \'productAudit\'">\
            <div v-for="p in waitProducts" class="card" style="box-shadow:none;border:1px solid #eee">\
                <div style="display:flex;gap:16px">\
                    <div style="display:flex;gap:8px">\
                        <img v-for="img in p.images" :src="img" style="width:80px;height:80px;object-fit:cover;border-radius:4px">\
                    </div>\
                    <div style="flex:1">\
                        <div style="font-size:15px">{{ p.name }}　<span class="tag">{{ p.condition }}</span></div>\
                        <div style="color:#d4380d;margin:6px 0">￥{{ fmtMoney(p.price) }}　库存 {{ p.stock }}</div>\
                        <div style="color:#888">店铺：{{ p.shopName }}　分类：{{ p.category || \'未分类\' }}</div>\
                        <div style="color:#555;margin-top:6px">{{ p.description }}</div>\
                        <div style="margin-top:10px">\
                            <button class="btn btn-sm" @click="auditProduct(p, true)">通过上架</button>\
                            <button class="btn btn-danger btn-sm" @click="auditProduct(p, false)">拒绝</button>\
                            <label style="margin-left:16px"><input type="checkbox" :checked="p.banner === 1" @change="setBanner(p, $event)"> 设为首页轮播推荐位</label>\
                            <span style="color:#999;font-size:12px;margin-left:8px">勾选后商品上架时才在首页轮播生效</span>\
                        </div>\
                    </div>\
                </div>\
            </div>\
            <div class="empty" v-else>没有待审核的商品</div>\
        </div>\
        <div class="card" v-if="tab === \'users\'">\
            <div class="search-bar">\
                <input v-model="userKeyword" placeholder="按用户名搜索">\
                <button class="btn" @click="loadUsers">搜索</button>\
                <button class="btn btn-plain" @click="autoAdjustLevels">按满意度与交易额自动评级</button>\
            </div>\
            <table class="table" v-if="users.length">\
                <tr><th>用户名</th><th>角色</th><th>姓名</th><th>城市</th><th>余额</th><th>积分</th><th>买家好评率</th><th>状态</th><th>操作</th></tr>\
                <tr v-for="u in users">\
                    <td>{{ u.username }}</td>\
                    <td>{{ roleText(u.role) }}<span v-if="u.role === 1"> {{ u.level }}级</span></td>\
                    <td>{{ u.realName }}</td>\
                    <td>{{ u.city }}</td>\
                    <td>￥{{ fmtMoney(u.balance) }}</td>\
                    <td>{{ u.points }}</td>\
                    <td>{{ u.buyerGoodRate || \'暂无\' }}</td>\
                    <td>{{ uStatusText(u.status) }}\
                        <span v-if="u.status === 2 && u.banUntil" style="display:block;color:#999;font-size:12px">解禁 {{ u.banUntil }}</span>\
                        <span v-if="u.status === 3" style="display:block;color:#999;font-size:12px">永久封禁，无解禁时间</span>\
                    </td>\
                    <td>\
                        <div v-if="u.role !== 2" style="display:flex;flex-wrap:wrap;gap:6px">\
                            <input class="inline-input" type="number" min="1" step="0.01" v-model.number="u.rechargeAmount" placeholder="充值">\
                            <button class="btn btn-sm" @click="recharge(u)">充值</button>\
                            <select v-if="u.role === 1" class="inline-input" v-model.number="u.newLevel">\
                                <option v-for="n in 5" :value="n">{{ n }}级</option>\
                            </select>\
                            <button class="btn btn-plain btn-sm" v-if="u.role === 1" @click="setLevel(u)">设级</button>\
                            <button class="btn btn-danger btn-sm" v-if="u.status !== 2" @click="ban(u)">封禁</button>\
                            <button class="btn btn-plain btn-sm" v-else @click="unban(u)">解禁</button>\
                            <button class="btn btn-danger btn-sm" v-if="u.role === 1 && u.status === 1" @click="closeShop(u)">关店</button>\
                            <button class="btn btn-plain btn-sm" v-if="u.role === 1 && u.status === 4" @click="openShop(u)">恢复开店</button>\
                            <button class="btn btn-plain btn-sm" @click="editUser(u)">编辑</button>\
                            <button class="btn btn-danger btn-sm" @click="delUser(u)">删除</button>\
                        </div>\
                    </td>\
                </tr>\
            </table>\
        </div>\
        <div class="card" v-if="tab === \'products\'">\
            <div class="search-bar">\
                <input v-model="productKeyword" placeholder="按商品名称搜索">\
                <button class="btn" @click="loadAllProducts">搜索</button>\
                <span style="align-self:center;color:#999;font-size:12px">轮播推荐位仅在商品上架后在首页展示</span>\
            </div>\
            <table class="table" v-if="allProducts.length">\
                <tr><th>商品</th><th>店铺</th><th>价格</th><th>库存</th><th>状态</th><th>首页轮播</th></tr>\
                <tr v-for="p in allProducts">\
                    <td>\
                        <img v-if="p.image" :src="p.image" style="width:40px;height:40px;object-fit:cover;border-radius:4px">\
                        <span style="margin-left:8px">{{ p.name }}</span>\
                    </td>\
                    <td>{{ p.shopName }}</td>\
                    <td>￥{{ fmtMoney(p.price) }}</td>\
                    <td>{{ p.stock }}</td>\
                    <td>{{ pStatusText(p.status) }}</td>\
                    <td>\
                        <label><input type="checkbox" :checked="p.banner === 1" @change="toggleBanner(p, $event)"> 设为轮播</label>\
                        <span v-if="p.status !== 1" style="color:#999;font-size:12px">（上架后生效）</span>\
                    </td>\
                </tr>\
            </table>\
            <div class="empty" v-else>暂无商品</div>\
        </div>\
        <div class="card" v-if="tab === \'blacklist\'">\
            <table class="table" v-if="blacklist.length">\
                <tr><th>被拉黑用户</th><th>拉黑来源</th><th>时间</th><th>操作</th></tr>\
                <tr v-for="b in blacklist">\
                    <td>{{ b.blockedName }}</td>\
                    <td>{{ b.blockerId === 0 ? \'平台\' : \'商家 \' + b.blockerId }}</td>\
                    <td>{{ b.createTime }}</td>\
                    <td><button class="btn btn-plain btn-sm" v-if="b.blockerId === 0" @click="unblack(b)">移出</button></td>\
                </tr>\
            </table>\
            <div class="empty" v-else>平台黑名单为空</div>\
            <div style="margin-top:12px">\
                <input class="inline-input" style="width:150px" v-model.number="newBlackId" placeholder="用户 id">\
                <button class="btn btn-danger" @click="blackUser">平台拉黑</button>\
            </div>\
        </div>\
        <div class="card" v-if="tab === \'logs\'">\
            <table class="table" v-if="logs.length">\
                <tr><th>时间</th><th>操作人</th><th>操作</th><th>详情</th></tr>\
                <tr v-for="l in logs" :key="l.id">\
                    <td>{{ l.createTime }}</td>\
                    <td>{{ l.operatorName }}</td>\
                    <td>{{ l.action }}</td>\
                    <td>{{ l.detail }}</td>\
                </tr>\
            </table>\
            <div class="empty" v-else>暂无操作日志</div>\
        </div>\
    </div>',
    data: function () {
        return {
            tab: 'userAudit',
            stats: {}, waitUsers: [], waitProducts: [],
            users: [], userKeyword: '', blacklist: [], newBlackId: null,
            allProducts: [], productKeyword: '', logs: []
        };
    },
    created: function () {
        this.loadStats();
        this.switchTab('userAudit');
    },
    methods: {
        fmtMoney: fmtMoney,
        roleText: roleText,
        uStatusText: userStatusText,
        pStatusText: productStatusText,
        switchTab: function (tab) {
            this.tab = tab;
            if (tab === 'userAudit') this.loadWaitUsers();
            if (tab === 'productAudit') this.loadWaitProducts();
            if (tab === 'products') this.loadAllProducts();
            if (tab === 'users') this.loadUsers();
            if (tab === 'blacklist') this.loadBlacklist();
            if (tab === 'logs') this.loadLogs();
        },
        loadStats: function () {
            var self = this;
            API.get('/admin/stats').then(function (s) { self.stats = s; });
        },
        loadWaitUsers: function () {
            var self = this;
            API.get('/admin/users/waitAudit').then(function (list) { self.waitUsers = list; });
        },
        loadWaitProducts: function () {
            var self = this;
            API.get('/admin/products/waitAudit').then(function (list) { self.waitProducts = list; });
        },
        loadAllProducts: function () {
            var self = this;
            API.get('/admin/products', { keyword: this.productKeyword || null }).then(function (list) {
                self.allProducts = list;
            });
        },
        toggleBanner: function (p, e) {
            var self = this;
            var banner = e.target.checked;
            API.post('/admin/products/' + p.id + '/banner', { banner: banner }).then(function () {
                p.banner = banner ? 1 : 0;
            });
        },
        loadUsers: function () {
            var self = this;
            API.get('/admin/users', { keyword: this.userKeyword || null }).then(function (list) {
                self.users = list;
            });
        },
        loadBlacklist: function () {
            var self = this;
            API.get('/admin/blacklist').then(function (list) { self.blacklist = list; });
        },
        loadLogs: function () {
            var self = this;
            API.get('/admin/logs').then(function (list) { self.logs = list; });
        },
        auditUser: function (u, agree) {
            var self = this;
            API.post('/admin/users/' + u.id + '/audit', { agree: agree }).then(function () {
                self.loadWaitUsers();
                self.loadStats();
            });
        },
        auditProduct: function (p, agree) {
            var self = this;
            API.post('/admin/products/' + p.id + '/audit', { agree: agree }).then(function () {
                self.loadWaitProducts();
                self.loadStats();
            });
        },
        setBanner: function (p, e) {
            var self = this;
            API.post('/admin/products/' + p.id + '/banner', { banner: e.target.checked }).then(function () {
                self.loadWaitProducts();
            });
        },
        recharge: function (u) {
            var self = this;
            if (!u.rechargeAmount || u.rechargeAmount <= 0) {
                toast('请输入充值金额');
                return;
            }
            API.post('/admin/users/' + u.id + '/recharge', { amount: u.rechargeAmount }).then(function () {
                toast('充值成功');
                self.loadUsers();
            });
        },
        setLevel: function (u) {
            var self = this;
            if (!u.newLevel) u.newLevel = u.level;
            API.post('/admin/users/' + u.id + '/level', { level: u.newLevel }).then(function () {
                toast('等级已设置');
                self.loadUsers();
            });
        },
        ban: function (u) {
            var self = this;
            var days = prompt('输入封禁天数', '7');
            if (!days) return;
            API.post('/admin/users/' + u.id + '/ban', { days: parseInt(days) }).then(function () {
                self.loadUsers();
            });
        },
        unban: function (u) {
            var self = this;
            API.post('/admin/users/' + u.id + '/unban').then(function () { self.loadUsers(); });
        },
        closeShop: function (u) {
            var self = this;
            if (!confirm('确定让该店铺全部商品下架？')) return;
            API.post('/admin/users/' + u.id + '/closeShop').then(function () {
                toast("关店下架成功");
                self.loadUsers();
            });
        },
        openShop: function (u) {
            var self = this;
            if (!confirm('确定恢复开店？该商家所有下架商品会自动上架')) return;
            API.post('/admin/users/' + u.id + '/openShop').then(function () { 
                toast("恢复开店成功");
                self.loadUsers();
            });
        },
        delUser: function (u) {
            var self = this;
            if (!confirm('确定删除用户 ' + u.username + '？')) return;
            API.del('/admin/users/' + u.id).then(function () { self.loadUsers(); });
        },
        // 管理员修改用户基本资料
        editUser: function (u) {
            var self = this;
            var realName = prompt('姓名', u.realName || '');
            if (realName === null) return;
            var phone = prompt('手机号', u.phone || '');
            if (phone === null) return;
            var email = prompt('邮箱', u.email || '');
            if (email === null) return;
            var city = prompt('城市', u.city || '');
            if (city === null) return;
            API.put('/admin/users', {
                id: u.id, realName: realName, phone: phone, email: email, city: city
            }).then(function () {
                toast('保存成功');
                self.loadUsers();
            });
        },
        // 根据好评率与交易额动态调整商家等级
        autoAdjustLevels: function () {
            var self = this;
            if (!confirm('将根据商家好评率与已完成订单交易额重新计算商家等级，确定继续？')) return;
            API.post('/admin/merchants/adjustLevels').then(function (count) {
                toast('已调整 ' + (count || 0) + ' 个商家的等级');
                self.loadUsers();
            });
        },
        blackUser: function () {
            var self = this;
            if (!this.newBlackId) {
                toast('请输入用户 id');
                return;
            }
            API.post('/admin/blacklist/platform/' + this.newBlackId).then(function () {
                self.newBlackId = null;
                self.loadBlacklist();
            });
        },
        unblack: function (b) {
            var self = this;
            API.del('/admin/blacklist/platform/' + b.blockedUserId).then(function () {
                self.loadBlacklist();
            });
        }
    }
};
