/*
 * 【组员四·前端实现｜业务对应组员三·后台管理】
 * 审核退出与举报、查看信用分与教学评价、启停账号、维护分类和查看流水。需求管理复用 offers.js。
 */

function category(id) {
    form(id ? '编辑技能' : '添加技能',
        `<input name="body" value="${skill(id)}" placeholder="技能名称" required maxlength="32" pattern=".*\\S.*">`,
        'skill', id)
}

function deleteSkill(id) {
    const item = d.skills.find(s => s.id === id)
    if (confirm(`确定删除技能「${item.title}」吗？删除后无法恢复。`)) act('deleteSkill', id)
}

function skillRows(query = '') {
    // 输入框每次变化只重画分类列表。trim 去掉两端空白，两边都转成小写后再比较，所以输入 Java 或 java 可以找到同一分类。
    const keyword = query.trim().toLowerCase()
    return d.skills.filter(s => s.title.toLowerCase().includes(keyword))
        .map(s => `<div class="skill-row"><span>${esc(s.title)}</span>
            ${link('编辑', 'category(' + s.id + ')')}
            ${btn('删除', 'deleteSkill(' + s.id + ')', 'delete-skill')}</div>`).join('')
        || (keyword ? '<p>没有找到匹配的技能。</p>' : '<p>暂无技能，请添加技能。</p>')
}

function admin(tab) {
    if (tab === 'people') {
        return '<h1>用户与评价</h1>' + d.people.map(p => {
            const reviews = d.reviews.filter(t => t.teacher === p.id && t.stars)
            return `<article>
                <div class="row">${face(p)}<strong>${esc(p.name)}</strong>
                    <b>信用分 ${p.score}</b>
                    <span>教学评分 ${p.rating == null ? '暂无评价' : p.rating + ' / 5'}</span>
                    ${p.id === d.me ? '<small>当前账号</small>' : link(p.active ? '停用账号' : '启用账号', `act('toggle',${p.id})`)}
                </div>
                ${reviews.length ? `<details><summary>教学评价（${reviews.length} 条）</summary>
                    ${reviews.map(t => `<p>${t.stars} 星 · ${esc(t.body)}</p>`).join('')}</details>` : ''}
            </article>`
        }).join('')
    }
    if (tab === 'history') return '<h1>信用流水</h1><article>' + historyRows() + '</article>'
    if (tab === 'skills') {
        return `<h1>技能分类</h1><div class="row">
            <input type="search" aria-label="搜索技能名称" placeholder="搜索技能名称" oninput="el('skillRows').innerHTML = skillRows(this.value)">
            ${btn('＋ 添加技能', 'category(0)')}</div>
            <div class="skill-list" id="skillRows">${skillRows()}</div>`
    }
    return `<h1>审核中心</h1><section>${d.people.length} 位用户　${d.offers.length} 条可用需求　${d.count} 个技能环　${d.reports.filter(x => x.decision === '待审核').length} 项待审核</section><h2>退出与举报审核</h2>`
        + (d.reports.map(x => `<article>#${x.cid} · ${name(x.author)} ${x.author === x.target ? "退出技能环 · 退出原因" : "举报 " + name(x.target)} · ${esc(x.body)} · ${x.decision}<br>${x.decision === '待审核' ? [0, d.reports.some(y => y.cid === x.cid && y.target === x.target && y.author === y.target) ? 5 : 10].map(n => link(n ? '扣 ' + n + ' 分' : '驳回', `act('audit',${x.id},${n})`)).join('') : ''}</article>`).join('') || empty)
}
