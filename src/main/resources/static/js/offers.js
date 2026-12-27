/*
 * 【组员四·前端实现｜业务对应组员二】
 * 发布交换需求弹窗、探索页卡片渲染、按关键词和能教技能筛选、下架自己的需求入口。
 */

// 发布交换需求：name="id" 是能教技能，name="n" 是能学技能，name="body" 是备注。
function publish() {
    form(
        '发布交换需求',
        '我能教<select name="id">' + opts() + '</select>'
            + '想学习<select name="n">' + opts() + '</select>'
            + '<textarea name="body" maxlength="160" placeholder="介绍你的经验和空闲时间"></textarea>',
        'post'
    )
}

// 探索/需求管理页：d.offers 来自 /data，后端 available() 已过滤 visible=1、active=1、cid is null。
// 筛选器非空时只比较能教技能 o.teach；关键词在发布人姓名、备注、能教技能名、想学技能名中做前端包含匹配。
function explore() {
    const filter = el('filter')
    const query = el('query')
    // 搜索时直接筛选浏览器内已有的数据。filter 留下符合条件的项，下面的 map 把每项变成卡片，join 把卡片拼成一段 HTML。
    // 下拉框的 value 是字符串，o.teach 是数字。这里用 == 会做类型转换，改成 === 前应先统一两边的类型。
    const list = d.offers.filter(o =>
        (!filter.value || o.teach == filter.value)
        && [o.name, o.note, skill(o.teach), skill(o.learn)].join(' ').includes(query.value)
    )
    // 只有自己的需求或管理员才显示“下架”按钮；后端 OfferService.hide 仍会再次校验权限。
    el('cards').innerHTML = list.map(o => `<article><div class="row">${face(person(o.uid))}${esc(o.name)}<small>信用 ${o.score}</small></div><h2>${skill(o.teach)}</h2><b>想学 · ${skill(o.learn)}</b><p>${esc(o.note)}</p>${d.admin ? '' : link('查看主页', 'profile(' + o.uid + ')')}${d.me === o.uid || d.admin ? link('下架', "act('hide'," + o.id + ")") : ''}</article>`).join('') || empty
}
