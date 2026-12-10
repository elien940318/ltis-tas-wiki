-- R-045 이전: 대시보드·키워드 태그 구름(CommonManage.getTagList). 최근 한 달 모든 리비전의 태그 행을 세고 공간 권한을 보지 않는다
SELECT we_tag AS weTag, COUNT(*) AS tagCnt
  FROM we_wiki_tag
 WHERE we_use_yn = 'Y' AND we_ins_date >= DATE_SUB(NOW(), INTERVAL 1 MONTH)
 GROUP BY we_tag
 ORDER BY tagCnt DESC, weTag
 LIMIT 50
