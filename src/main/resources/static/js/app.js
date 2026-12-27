/*
 * 【组员四·前端交互总入口】
 * 根据地址栏 hash 路由到对应页面，启动时调用 core.js 的 refresh() 读取 /data。
 * 本文件必须最后加载；各页面函数由前面的功能脚本提供。
 */
function render() {
    // 【组员四·答辩起点】普通用户默认进入探索页。管理员只访问后台导航列出的页面，其他地址回到审核中心。
    // 沿调用顺序找代码：hash 改变 → refresh 取数据 → render 选页面 → rings 生成内容 → innerHTML 更新页面。
    const requested = location.hash.slice(1)
    const tab = d.admin && !Array.from(document.querySelectorAll('nav [data-admin]')).some(a => a.hash === location.hash)
        ? 'admin' : requested || 'explore'
    document.querySelectorAll('nav a').forEach(a => a.classList.toggle('on', a.hash === '#' + tab))
    // user-数字：查看某个用户主页；profile：自己的主页（业务对应组员二）。
    if (d.admin && tab !== 'offers') {
        app.innerHTML = admin(tab)
        return
    }
    if (tab.startsWith('user-') && person(Number(tab.slice(5)))) return profile(Number(tab.slice(5)))
    if (tab === 'profile') return profile(d.me)
    if (tab === 'match') app.innerHTML = matches()
    else if (tab === 'rings') app.innerHTML = rings()
    else {
        // 【组员四·前端实现｜业务对应组员二】探索页骨架：发布按钮、关键词输入框、技能筛选器，卡片由 explore() 填充。
        const heading = d.admin ? '<h1>需求管理</h1>' : `<section><small>技能探索</small><h1>你会的，正是别人想学的。</h1>${btn('＋ 发布需求', 'publish()')}</section>`
        app.innerHTML = `${heading}<div class="row"><input id="query" placeholder="搜索技能或伙伴" oninput="explore()"><select id="filter" onchange="explore()"><option value="">全部技能</option>${opts()}</select></div><div class="grid" id="cards"></div>`
        explore()
    }
}

// 浏览器前进/后退或修改 hash 时重新取数据；脚本加载完成后进行首次数据请求。
window.onhashchange = refresh
refresh()
