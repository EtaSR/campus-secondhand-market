/**
 * axios 请求封装
 * 统一处理返回结构与错误提示
 */
var API = (function () {
    var instance = axios.create({
        baseURL: '/api',
        timeout: 10000,
        withCredentials: true
    });

    // 响应拦截，code 非 0 时弹出业务错误，silent 请求不弹窗
    instance.interceptors.response.use(function (response) {
        var body = response.data;
        if (body && typeof body.code !== 'undefined') {
            if (body.code !== 0) {
                if (!response.config._silent) {
                    toast(body.message || '操作失败', 'error');
                }
                return Promise.reject(new Error(body.message));
            }
            return body.data;
        }
        return body;
    }, function (error) {
        if (!error.config || !error.config._silent) {
            toast('网络异常，请稍后重试', 'error');
        }
        return Promise.reject(error);
    });

    return {
        get: function (url, params, silent) {
            var config = { params: params };
            if (silent) config._silent = true;
            return instance.get(url, config);
        },
        post: function (url, data) {
            return instance.post(url, data || {});
        },
        put: function (url, data) {
            return instance.put(url, data || {});
        },
        del: function (url) {
            return instance.delete(url);
        },
        upload: function (file) {
            var form = new FormData();
            form.append('file', file);
            return instance.post('/upload', form, {
                headers: { 'Content-Type': 'multipart/form-data' }
            });
        }
    };
})();

/**
 * 统一消息提示，3 秒后自动消失
 * type 可选 success / error，默认普通提示
 */
function toast(message, type) {
    var box = document.createElement('div');
    box.className = 'toast' + (type ? ' toast-' + type : '');
    box.textContent = message;
    document.body.appendChild(box);
    setTimeout(function () {
        box.className += ' toast-hide';
        setTimeout(function () {
            if (box.parentNode) {
                box.parentNode.removeChild(box);
            }
        }, 300);
    }, 3000);
}

/** 金额显示，保留两位小数 */
function fmtMoney(v) {
    if (v === null || v === undefined) return '0.00';
    return Number(v).toFixed(2);
}

/** 状态文字映射 */
function orderStatusText(s) {
    var map = { 0: '待收货', 1: '已完成', 2: '退货申请中', 3: '已退货', 4: '待发货' };
    return map[s] || '未知';
}

function productStatusText(s) {
    var map = { 0: '待审核', 1: '在售', 2: '已下架', 3: '已售出锁定' };
    return map[s] || '未知';
}

function userStatusText(s) {
    var map = { 0: '待审核', 1: '正常', 2: '已封禁' };
    return map[s] || '未知';
}

function roleText(r) {
    var map = { 0: '普通用户', 1: '商家', 2: '管理员' };
    return map[r] || '未知';
}
