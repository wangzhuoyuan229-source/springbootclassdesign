-- 仅在独立本地演示库中导入一次。
START TRANSACTION;
INSERT INTO person(name,pw,admin) VALUES ('admin','$2y$10$u7kA5Tw7tlx9dw3vZthaO.0lj5xrwYbzolsj9f0fFVP3S32F/mwoG',1);
INSERT INTO person(name,pw,score)
SELECT x.nick,p.pw,x.credit FROM person p CROSS JOIN (
 SELECT '小王' nick,80 credit UNION ALL SELECT '小李',95 UNION ALL SELECT '小张',93 UNION ALL SELECT '小陈',90
) x WHERE p.name='admin';
INSERT INTO offer(uid,give_id,want_id,note)
SELECT id,CASE name WHEN '小王' THEN 1 WHEN '小李' THEN 3 ELSE 2 END,
CASE name WHEN '小王' THEN 2 WHEN '小张' THEN 3 ELSE 1 END,
CASE name WHEN '小王' THEN '从校园人像开始，练习光线和构图。' WHEN '小李' THEN '一起把旅行素材剪成一分钟短片。' WHEN '小张' THEN '从三个和弦学起，练习弹唱。' ELSE '周末一起练习指弹和节奏。' END
FROM person WHERE name IN ('小王','小李','小张','小陈');
COMMIT;
