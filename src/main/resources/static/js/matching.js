/*
 * 【组员四·前端实现｜业务对应组员一】
 * 智能匹配页面：展示 MatchingService 返回的推荐路径与推荐分，提供邀请按钮。
 */
// 追问：推荐分在哪里算？这里读取 d.matches 展示，公式在组员一的 MatchingService.rank。
// 点击邀请时，path.map 只取需求编号，数组放进模板字符串会用逗号连接。组员三的 invite 再按相同顺序核对。
function matches() {
    return '<h1>找到互补的伙伴</h1><p>按其他成员的平均信用分 × 60% ＋ 最低信用分 × 40% 排序</p>'
        + (d.matches.map(({ path, points }) => `<article><div class="row"><h2>我教${skill(path[0].teach)}，想学${skill(path[0].learn)}</h2><b>推荐分 ${points}</b></div>${path.map((o, i) => `<div class="row">${face(person(o.uid))}${o.name} · 信用 ${o.score}<span>教${skill(o.teach)} → ${path[(i + 1) % path.length].name}</span></div>`).join('')}${btn('邀请' + (path.length - 1) + ' 位伙伴', `act('invite',0,0,'${path.map(o => o.id)}').then(() => location.hash='rings')`)}</article>`).join('')
            || '<p>暂无互补组合。请先发布需求，或检查待确认的邀请。</p>' + btn('发布需求', 'publish()'))
}
