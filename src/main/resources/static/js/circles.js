/*
 * 【组员四·前端实现｜业务对应组员三】
 * 我的技能环、邀请答复、确认已学、退出、评价、举报等交互界面。
 */
const text = '<textarea required name="body" maxlength="200"></textarea>'

// 展示 d.rings（技能环和进度）与 d.tasks（教学任务和评价），按钮通过 act(op,...) 调后端 CircleController / ReviewController。
function rings() {
    return '<h1>我的技能环</h1>' + btn('刷新进度', 'refresh()') + (d.rings.map(r => {
        // 例如同一人参加过两个环，d.tasks 里会混有两个环的课。先按当前环编号筛选，再数已完成的课，进度才不会串到另一个环。
        const ts = d.tasks.filter(t => t.cid === r.id)
        const done = ts.filter(t => t.done).length
        return `<article><div class="row"><h2>${ts.length} 人环 · #${r.id}</h2><b>${r.state}</b></div>
 ${r.state === '待确认' ? '等待 ' + r.pending + ' 人确认 · ' + esc(r.deadline).slice(0, 16).replace('T', ' ') : '教学进度 ' + done + ' / ' + ts.length}<progress value="${done}" max="${ts.length}"></progress>
 ${ts.map(t => `<div class="row">${name(t.teacher)} → ${name(t.student)} · ${skill(t.sid)}
 ${t.done ? '✓ 已完成' : t.student === d.me && r.state === '进行中' ? btn('确认已学', `act('done',${t.id})`) : ''}
 ${t.done && t.student === d.me && !t.stars && ['已完成', '已终止'].includes(r.state) ? link('评价', `review(${t.id})`) : ''}
 ${t.teacher !== d.me && ['进行中', '已完成', '已终止'].includes(r.state) ? link('举报', `report(${r.id},${t.teacher})`) : ''}</div>`).join('')}
 ${r.state === '待确认' && !r.accepted ? btn('接受', `act('accept',${r.id})`) + link('拒绝', `act('reject',${r.id})`) : ''}
 ${r.state === '进行中' ? link('退出技能环', `exitCircle(${r.id})`) : ''}</article>`
    }).join('') || empty)
}

// 【组员四·前端交互｜对应组员三退出流程】用页面内 dialog 做退出确认，不依赖可能被浏览器/内嵌页面屏蔽的原生 confirm()。
// 确认退出时将去除首尾空白的原因作为 body 提交；成功后 core.js 的 send() 关闭弹窗并刷新，状态显示“已终止”。
function exitCircle(id) {
    if (modal.open) modal.close()
    modal.innerHTML = `<form><h2>退出技能环</h2><p>退出将终止全组交换，保留已完成的教学任务和信用记录。</p><label>退出原因（必填，管理员可见）<textarea name="body" required maxlength="200" rows="4" placeholder="请说明退出原因，最多 200 字"></textarea></label><button type="submit" id="confirmExitCircle">确认退出</button><button type="button" class="light" onclick="modal.close()">取消</button></form>`
    const confirmButton = modal.querySelector('#confirmExitCircle')
    modal.querySelector('form').onsubmit = async e => {
        e.preventDefault()
        const reason = e.target.elements.body.value.trim()
        if (!reason) {
            alert('请填写退出原因')
            return
        }
        // 先禁用按钮，避免等待响应时连续点击。后台仍要检查环的状态，因为其他成员也可能在此期间操作。
        confirmButton.disabled = true
        confirmButton.textContent = '正在退出…'
        try {
            const success = await act('exit', id, 0, reason)
            if (!success) {
                confirmButton.disabled = false
                confirmButton.textContent = '确认退出'
            }
        } catch (error) {
            confirmButton.disabled = false
            confirmButton.textContent = '确认退出'
            alert('网络异常，请稍后重试')
        }
    }
    modal.showModal()
}

// 评价和举报弹窗：复用 core.js 的 form()，分别提交 op=review / report 给 ReviewController。
function review(id) {
    form('评价教学', '星级<input type="number" name="n" min="1" max="5" value="5">' + text, 'review', id)
}

function report(id, n) {
    form('说明举报原因', '<input type="hidden" name="n" value="' + n + '">' + text, 'report', id)
}
