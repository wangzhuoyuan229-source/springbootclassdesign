/*
 * 【组员四·前端实现｜业务对应组员二、组员三】
 * 个人主页展示（组员二）、信用等级与流水（组员三信用评分展示）、教学评价（组员三）、头像上传入口（组员二）。
 */

// p.score 是信用分（决定信用等级）；p.rating 是 review.stars 平均教学评分，为空显示“暂无评价”。
// 答辩时分清 id 与 d.me：前者是正在查看的人，后者是当前登录的人。看别人的主页时两者不同。
// 信用分从用户记录读取，平均星级由 ProfileService 根据教学评价统计。没有评价时不能当作零星。
function profile(id) {
    if (id !== d.me) location.hash = 'user-' + id
    const p = person(id)
    const s = p.score
    app.innerHTML = `<section>${face(p)}<h1>${name(id)}</h1>信用 ${s} · ${s >= 95 ? '卓越' : s >= 85 ? '优秀' : s >= 75 ? '良好' : s >= 60 ? '一般' : '待提升'}　教学评分 ${p.rating ?? '暂无评价'}</section>`
        + (id === d.me ? link('更换头像', 'upload()') + '<h2>信用记录</h2>' + historyRows(id) : '')
        + '<h2>教学评价</h2>'
        + (d.reviews.filter(t => t.teacher === id && t.stars).map(t => '<p>' + t.stars + ' 星 · ' + esc(t.body) + '</p>').join('') || empty)
}

// 有 id 时筛选该用户流水（查看别人主页不显示历史）；不传 id 时管理员后台显示全部流水。
function historyRows(id) {
    return d.history.filter(x => !id || x.uid === id)
        .map(x => `<p>${name(x.uid)} · ${esc(x.created).slice(0, 10)} · ${x.reason} · ${x.delta}</p>`)
        .join('') || empty
}

// 【组员二】更换头像：文件字段名必须叫 file，与后端 @RequestParam("file") MultipartFile 对应。
// 选择文件后 form() 的 onsubmit 会调用 send(f, '/avatar')，以 multipart/form-data 提交。
function upload() {
    form(
        '上传头像',
        '<input type="file" name="file" required accept="image/jpeg,image/png">',
        'avatar'
    )
}
