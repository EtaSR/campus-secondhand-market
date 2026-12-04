/**
 * 登录与注册视图
 */
var LoginView = {
    template: '\
<div class="auth-wrap">\
    <div class="card">\
        <div class="auth-tabs">\
            <span :class="{active: tab === \'login\'}" @click="tab = \'login\'">登录</span>\
            <span :class="{active: tab === \'register\'}" @click="tab = \'register\'">注册</span>\
        </div>\
        <div v-if="error" class="alert alert-error">{{ error }}</div>\
        <div v-if="tab === \'login\'">\
            <div class="form-item">\
                <label>用户名</label>\
                <input v-model="loginForm.username" placeholder="请输入用户名">\
            </div>\
            <div class="form-item">\
                <label>密码</label>\
                <input type="password" v-model="loginForm.password" placeholder="请输入密码">\
            </div>\
            <div class="form-item">\
                <label>验证码</label>\
                <div class="captcha-row">\
                    <input v-model="loginForm.captcha" placeholder="不区分大小写">\
                    <img :src="captchaUrl" @click="refreshCaptcha" title="点击刷新">\
                </div>\
            </div>\
            <button class="btn" style="width:100%" @click="doLogin">登 录</button>\
        </div>\
        <div v-else>\
            <div class="form-item">\
                <label>注册身份</label>\
                <select v-model.number="regForm.role">\
                    <option :value="0">普通用户</option>\
                    <option :value="1">商家</option>\
                </select>\
            </div>\
            <div class="form-item">\
                <label>用户名</label>\
                <input v-model="regForm.username" @input="validateRegister">\
                <div class="err" v-if="errors.username">{{errors.username}}</div>\
            </div>\
            <div class="form-item">\
                <label>密码</label>\
                <input type="password" v-model="regForm.password" @input="validateRegister">\
                <div class="err" v-if="errors.password">{{errors.password}}</div>\
            </div>\
            <div class="form-item">\
                <label>姓名</label>\
                <input v-model="regForm.realName" @input="validateRegister">\
                <div class="err" v-if="errors.realName">{{errors.realName}}</div>\
            </div>\
            <div class="form-item">\
                <label>性别</label>\
                <select v-model.number="regForm.gender">\
                    <option :value="1">男</option>\
                    <option :value="0">女</option>\
                </select>\
            </div>\
            <div class="form-item">\
                <label>手机号</label>\
                <input v-model="regForm.phone" @input="validateRegister">\
                <div class="err" v-if="errors.phone">{{errors.phone}}</div>\
            </div>\
            <div class="form-item">\
                <label>邮箱</label>\
                <input v-model="regForm.email" @input="validateRegister">\
                <div class="err" v-if="errors.email">{{errors.email}}</div>\
            </div>\
            <div class="form-item">\
                <label>城市</label>\
                <input v-model="regForm.city" placeholder="如 西安" @input="validateRegister">\
                <div class="err" v-if="errors.city">{{errors.city}}</div>\
            </div>\
            <div class="form-item">\
                <label>银行账号 16 位数字</label>\
                <input v-model="regForm.bankAccount" @input="validateRegister">\
                <div class="err" v-if="errors.bankAccount">{{errors.bankAccount}}</div>\
            </div>\
            <template v-if="regForm.role === 1">\
                <div class="form-item">\
                    <label>店铺名称</label>\
                    <input v-model="regForm.shopName" @input="validateRegister">\
                    <div class="err" v-if="errors.shopName">{{errors.shopName}}</div>\
                </div>\
                <div class="form-item">\
                    <label>营业执照图片</label>\
                    <div class="upload-area">\
                        <div class="img-box" v-if="regForm.licenseImg">\
                            <img :src="regForm.licenseImg">\
                            <span class="del" @click="regForm.licenseImg = \'\'">x</span>\
                        </div>\
                        <div class="upload-btn" v-else @click="pickLicense">+</div>\
                        <input type="file" ref="licenseFile" style="display:none" @change="uploadLicense">\
                    </div>\
                    <div class="err" v-if="errors.licenseImg">{{errors.licenseImg}}</div>\
                </div>\
                <div class="form-item">\
                    <label>身份证图片</label>\
                    <div class="upload-area">\
                        <div class="img-box" v-if="regForm.idCardImg">\
                            <img :src="regForm.idCardImg">\
                            <span class="del" @click="regForm.idCardImg = \'\'">x</span>\
                        </div>\
                        <div class="upload-btn" v-else @click="pickIdCard">+</div>\
                        <input type="file" ref="idCardFile" style="display:none" @change="uploadIdCard">\
                    </div>\
                    <div class="err" v-if="errors.idCardImg">{{errors.idCardImg}}</div>\
                </div>\
            </template>\
            <div class="form-item">\
                <label>验证码</label>\
                <div class="captcha-row">\
                    <input v-model="regForm.captcha" placeholder="不区分大小写" @input="validateRegister">\
                    <img :src="captchaUrl" @click="refreshCaptcha" title="点击刷新">\
                </div>\
                <div class="err" v-if="errors.captcha">{{errors.captcha}}</div>\
            </div>\
            <button class="btn" style="width:100%" @click="doRegister">注 册</button>\
            <div class="empty" style="padding:10px 0">注册后需要管理员审核通过才能登录</div>\
        </div>\
    </div>\
</div>',
    data: function () {
        return {
            tab: 'login',
            captchaUrl: '/api/auth/captcha?t=' + Date.now(),
            error: '',
            errors: {}, // 存放每个字段的错误
            loginForm: { username: '', password: '', captcha: '' },
            regForm: {
                role: 0, username: '', password: '', realName: '', gender: 1,
                phone: '', email: '', city: '', bankAccount: '',
                shopName: '', licenseImg: '', idCardImg: '', captcha: ''
            }
        };
    },
    methods: {
        refreshCaptcha: function () {
            this.captchaUrl = '/api/auth/captcha?t=' + Date.now();
        },
        // 前端校验函数：一次性校验所有字段，填充errors
        validateRegister: function () {
            console.log("校验执行了", this.regForm);
            var key;
            for(key in this.errors){
                delete this.errors[key];
            }
            var reg = this.regForm;
            var phoneReg = /^1[3-9]\d{9}$/;
            var bankReg = /^\d{16}$/;
            var emailReg = /^[\w-]+(\.[\w-]+)*@[\w-]+(\.[\w-]+)+$/;

            if (!reg.username || reg.username.trim().length < 3) {
                this.errors.username = "用户名至少3个字符";
            }
            if (!reg.password || reg.password.length < 6) {
                this.errors.password = "密码至少6位";
            }
            if (!reg.realName || reg.realName.trim() === "") {
                this.errors.realName = "请填写姓名";
            }
            if (!reg.phone || !phoneReg.test(reg.phone)) {
                this.errors.phone = "手机号格式不正确";
            }
            if (reg.email && !emailReg.test(reg.email)) {
                this.errors.email = "邮箱格式不正确";
            }
            if (!reg.bankAccount || !bankReg.test(reg.bankAccount)) {
                this.errors.bankAccount = "银行账号必须为16位数字";
            }
            if (reg.role === 1) {
                if (!reg.shopName || reg.shopName.trim() === "") {
                    this.errors.shopName = "商家必须填写店铺名称";
                }
                if (!reg.licenseImg || reg.licenseImg.trim() === "") {
                    this.errors.licenseImg = "商家必须上传营业执照";
                }
                if (!reg.idCardImg || reg.idCardImg.trim() === "") {
                    this.errors.idCardImg = "商家必须上传身份证照片";
                }
            }
            if (!reg.captcha || reg.captcha.trim() === "") {
                this.errors.captcha = "请填写验证码";
            }
            return Object.keys(this.errors).length === 0;
        },
        doLogin: function () {
            var self = this;
            this.error = '';
            API.post('/auth/login', this.loginForm).then(function (user) {
                self.$root.setUser(user);
                self.$router.push('/');
            }).catch(function () {
                self.refreshCaptcha();
            });
        },
        doRegister: function () {
            var self = this;
            this.error = '';
            // 先执行前端校验
            var pass = this.validateRegister();
            if (!pass) {
                // 前端校验不通过，直接停止，不发请求
                return;
            }
            // 前端校验通过，再提交后端
            API.post('/auth/register', this.regForm).then(function () {
                toast('注册成功，请等待管理员审核', 'success');
                // 清空上一个用户填写的信息，方便直接注册下一个用户
                self.resetRegForm();
                self.tab = 'login';
                self.refreshCaptcha();
            }).catch(function (err) {
                // 后端报错（用户名重复等）展示在顶部alert
                self.error = err.msg || '注册失败';
                self.refreshCaptcha();
            });
        },
        resetRegForm: function () {
            this.regForm = {
                role: 0, username: '', password: '', realName: '', gender: 1,
                phone: '', email: '', city: '', bankAccount: '',
                shopName: '', licenseImg: '', idCardImg: '', captcha: ''
            };
            this.errors = {};
        },
        pickLicense: function () { this.$refs.licenseFile.click(); },
        pickIdCard: function () { this.$refs.idCardFile.click(); },
        uploadLicense: function (e) { this.handleUpload(e, 'licenseImg'); },
        uploadIdCard: function (e) { this.handleUpload(e, 'idCardImg'); },
        handleUpload: function (e, field) {
            var self = this;
            var file = e.target.files[0];
            if (!file) return;
            API.upload(file).then(function (data) {
                self.regForm[field] = data.url;
            });
            e.target.value = '';
        }
    }
};
