/**
 * 应用入口
 * 根实例持有当前登录用户，路由使用 hash 模式
 */
var routes = [
    { path: '/', component: HomeView },
    { path: '/login', component: LoginView },
    { path: '/product/:id', component: ProductView },
    { path: '/shop/:id', component: ShopView },
    { path: '/cart', component: CartView },
    { path: '/orders', component: OrdersView },
    { path: '/publish', component: PublishView },
    { path: '/me', component: MeView },
    { path: '/admin', component: AdminView }
];

var router = new VueRouter({
    mode: 'hash',
    routes: routes
});

new Vue({
    el: '#app',
    router: router,
    data: {
        user: null,
        previewImg: ''
    },
    created: function () {
        this.refreshUser();
    },
    methods: {
        // 启动时恢复登录状态，未登录时静默处理
        refreshUser: function () {
            var self = this;
            API.get('/users/profile', null, true).then(function (p) {
                self.user = p;
            }).catch(function () {
                self.user = null;
            });
        },
        setUser: function (user) {
            this.user = user;
        },
        // 点击评价图放大预览
        previewImage: function (url) {
            if (url) {
                this.previewImg = url;
            }
        },
        logout: function () {
            var self = this;
            API.post('/auth/logout').then(function () {
                self.user = null;
                self.$router.push('/login');
            });
        }
    }
});
