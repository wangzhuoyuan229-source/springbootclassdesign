/*
 * 【组员四·前端基础/接口联调】
 * 全局页面状态 d、DOM 工具、转义函数、技能下拉选项，以及所有模块共用的 /data 与 /act 请求封装。
 * 本文件必须先于 offers.js、matching.js、profile.js、circles.js、admin.js、app.js 加载。
 */
let d

const el = id => document.getElementById(id)
const app = el('app')
const modal = el('modal')

// 把用户可控文本中的 & < > " 转义成 HTML 实体，避免备注等被当作 HTML 执行（XSS 防护）。
const esc = x => String(x ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')

const person = id => d.people.find(p => p.id === id)
const name = id => esc(person(id).name)
const skill = id => esc(d.skills.find(x => x.id === id)?.title)

// 有 avatar（data:image/...;base64,...）就显示图片，没有头像就显示姓名首字。
const face = p => p.avatar
    ? '<img alt="" src="' + p.avatar + '">'
    : '<span class="face">' + esc(p.name[0]) + '</span>'

const btn = (s, f, c = '') => `<button class="${c}" onclick="${f}">${s}</button>`
const link = (s, f) => btn(s, f, 'light')
const empty = '<p>这里暂时没有记录。</p>'

// 生成技能下拉选项：value 是 skill.id（后端校验用编号），显示文字是 skill.title（中文名称）。
const opts = () => d.skills
    .map(s => `<option value="${s.id}">${esc(s.title)}</option>`)
    .join('')

// 页面刷新：GET /data 取 JSON 并重新渲染；d.offers、d.matches 等字段均由后端 DashboardService 聚合。
async function refresh() {
    const r = await fetch('/data')
    // 登录过期时服务端可能重定向到登录页；fetch 跟随重定向后 r.redirected=true，整页刷新。
    if (r.redirected) return location.reload()
    // 追问：为什么要检查 ok？服务器即使响应 400，fetch 也可能正常拿到响应对象。网络断开和服务端返回错误是两种情况。
    if (!r.ok) {
        app.textContent = '读取失败，请检查服务或重新登录'
        return
    }
    // fetch 得到的是响应对象，json() 再把响应体解析成 JavaScript 数据。await 等待结果后才继续执行下面的渲染。
    // 现场排查：打开浏览器网络面板看 /data。如果响应中已有 offers 但界面为空，继续看 offers.js 的筛选条件。
    d = await r.json()
    // 按账号角色切换整组导航，后端 Service 独立校验操作权限。
    document.body.classList.toggle('backoffice', d.admin)
    document.querySelectorAll('nav a').forEach(a => a.hidden = a.hasAttribute('data-admin') !== d.admin)
    render()
}

// 所有修改操作的通用 POST 请求：默认 /act，上传头像时 path 为 /avatar。
// data 可为 URLSearchParams 或 FormData；CSRF 令牌来自 index.html 的 meta[name=csrf]。
async function send(data, path = '/act') {
    const r = await fetch(path, {
        method: 'POST',
        headers: { 'X-CSRF-TOKEN': document.querySelector('[name=csrf]').content },
        body: data
    })
    if (r.redirected) {
        location.reload()
        return false
    }
    // 后端校验失败返回 HTTP 400：弹出统一提示、保留弹窗，但仍刷新一次数据以显示最新状态。
    if (!r.ok) {
        if (r.status === 409 && data.get('op') === 'deleteSkill') {
            alert('已有需求使用该技能，无法删除。已下架的需求也会保留技能记录。')
        } else {
            alert('操作未完成，请核对输入和当前状态')
        }
        await refresh()
        return false
    }
    // 提交成功后关闭表单。直接点击按钮的操作可能没有打开弹窗。
    if (modal.open) {
        modal.close()
    }
    await refresh()
    return true
}

// 【组员四·接口联调】把业务参数打包成 URLSearchParams。
// 发布需求：op=post，id=能教技能，n=想学技能，body=备注；下架：op=hide，id=需求编号。
// 其余 op 由 circles.js、admin.js、profile.js 传入，后端按 op 参数路由到对应模块的 Controller。
function act(op, id = 0, n = 0, body = '') {
    return send(new URLSearchParams({ op, id, n, body }))
}

// 【组员四·前端交互】生成并打开 <dialog> 弹窗表单。阻止浏览器整页提交，改由 fetch 调后端。
function form(title, inputs, op, id = 0) {
    modal.innerHTML = `<form><h2>${title}</h2>${inputs}<button>确认</button><button type="button" class="light" onclick="modal.close()">取消</button></form>`
    modal.querySelector('form').onsubmit = e => {
        // 如果放任浏览器默认提交，页面会跳转。这里先取消默认行为，再按输入框的 name 取值，交给 send 异步发送。
        // 例如评价弹窗没有名为 id 的输入框，所以 f.get 取不到时会用打开弹窗时传入的课程编号。
        e.preventDefault()
        const f = new FormData(e.target)
        // 头像包含文件，必须使用 FormData 提交到 /avatar；其他操作走 /act。
        if (op === 'avatar') return send(f, '/avatar')
        act(op, f.get('id') || id, f.get('n') || 0, f.get('body') || '')
    }
    modal.showModal()
}
