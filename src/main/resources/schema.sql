-- ============================================================================
-- 【组员一·数据库设计】技能环数据库的 9 张表、主键/唯一约束及初始技能分类。
-- 业务归属：
--   * 组员二：person（注册与个人信息）、offer（交换需求发布/浏览/下架）；
--   * 组员三：skill 的后台分类维护，circle/member_link/lesson/review/complaint/ledger
--             （技能环邀请与交换流程、教学确认、评价、信用流水、举报审核）；
--   * 组员一：match 基于 offer/person/skill 的可用数据计算推荐，并负责整体表结构设计；
--   * skill 的分类列表由组员三后台写入、组员一的 Redis 缓存架构加速读取。
-- ============================================================================
-- 【组员一·答辩 2/6】小王在 person 有一条记录，摄影、吉他在 skill 各有一条记录。
-- 发布时 offer 保存小王的 uid、摄影的 give_id 和吉他的 want_id。visible=1 且 cid 为空表示可见且未占用。
-- 同一人能发多条需求。选参与者要比较 uid，发邀请要提交具体需求的 id。
-- 【组员一·读表方法】主键用来唯一定位一行。以发布为例，offer.uid 指向发布人，give_id 和 want_id 分别指向两条技能记录。
-- 这里的编号关系主要由业务代码维护。举例：OfferService.publish 会查两项技能是否都存在，不能只看列名就认为数据库会拦截无效编号。
CREATE TABLE IF NOT EXISTS person(id INT AUTO_INCREMENT PRIMARY KEY,name VARCHAR(32) UNIQUE NOT NULL,pw VARCHAR(100),avatar MEDIUMTEXT,score INT DEFAULT 80,active INT DEFAULT 1,admin INT DEFAULT 0);
CREATE TABLE IF NOT EXISTS skill(id INT AUTO_INCREMENT PRIMARY KEY,title VARCHAR(32) UNIQUE);
CREATE TABLE IF NOT EXISTS circle(id INT AUTO_INCREMENT PRIMARY KEY,state VARCHAR(20),deadline DATETIME);
CREATE TABLE IF NOT EXISTS offer(id INT AUTO_INCREMENT PRIMARY KEY,uid INT REFERENCES person(id),give_id INT REFERENCES skill(id),want_id INT REFERENCES skill(id),note VARCHAR(160),cid INT,visible INT DEFAULT 1);
-- 追问：三人环要存几行？circle 存 1 行整体状态，member_link 存 3 行成员确认情况，lesson 存 3 行谁教谁。
-- 联合主键 (cid,uid) 要求同一个人在同一个环只能出现一次，换一个环仍能参加。
CREATE TABLE IF NOT EXISTS member_link(cid INT,oid INT,uid INT,accepted INT,PRIMARY KEY(cid,uid));
CREATE TABLE IF NOT EXISTS lesson(id INT AUTO_INCREMENT PRIMARY KEY,cid INT,teacher INT,student INT,sid INT,done INT DEFAULT 0,UNIQUE(cid,student));
-- 追问：为什么拆分 offer 和 lesson？前者存交换意愿，后者存实际教学任务。
-- 中途终止时可以释放需求，同时保留已完成课程。UNIQUE(cid,student) 限制每人每环最多一条学习任务。
-- 为什么 review 不需要另设自增编号？直接把课程编号 lid 当主键，每节课最多对应一条评价，教师和学生可从 lesson 查到。
CREATE TABLE IF NOT EXISTS review(lid INT PRIMARY KEY,stars INT,body VARCHAR(200));
-- complaint 的组合唯一约束限制同一环内同一人对同一目标的重复记录。
-- ledger.ref 唯一。用同一个非空业务标识重复记账会触发约束。接下来从 DashboardController.data 看首页取数。
CREATE TABLE IF NOT EXISTS complaint(id INT AUTO_INCREMENT PRIMARY KEY,cid INT,author INT,target INT,body VARCHAR(200),decision VARCHAR(40) DEFAULT '待审核',UNIQUE(cid,author,target));
CREATE TABLE IF NOT EXISTS ledger(id INT AUTO_INCREMENT PRIMARY KEY,uid INT,delta INT,reason VARCHAR(60),ref VARCHAR(50) UNIQUE,created TIMESTAMP DEFAULT CURRENT_TIMESTAMP);
-- 仅首次初始化空库时添加示例技能，保留管理员的删除操作。
INSERT IGNORE INTO skill(id,title)
SELECT seed.id, seed.title FROM (
    SELECT 1 AS id, '摄影' AS title UNION ALL SELECT 2, '吉他'
    UNION ALL SELECT 3, '剪辑' UNION ALL SELECT 4, '素描' UNION ALL SELECT 5, '英语口语'
) seed WHERE NOT EXISTS (SELECT 1 FROM skill) AND NOT EXISTS (SELECT 1 FROM person);
