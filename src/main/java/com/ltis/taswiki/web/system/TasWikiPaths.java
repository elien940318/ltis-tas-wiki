package com.ltis.taswiki.web.system;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 앱이 쓰는 파일의 위치 (R-030, 5단계). 업로드·임시 파일·방문 기록은 웹앱 폴더 밖의 데이터 폴더에 둔다.
 *
 * 전에는 ServletContext.getRealPath("/resource/temp") 같은 웹앱 폴더 경로를 썼다. 실행형 WAR(java -jar)에는 펼친 폴더가 없어
 * null이 되고, 외장 Tomcat에서도 배포할 때마다 업로드 파일이 사라졌다.
 *
 * 데이터 폴더: taswiki.data-dir (application.yml, 환경 변수 TASWIKI_DATA_DIR). Docker는 볼륨을 붙인다.
 * 주소는 그대로다: /resource/temp/**, /resource/real/** 는 applicationContext-servlet.xml의 mvc:resources가 이 폴더에서 내려준다.
 */
@Component("tasWikiPaths")
public class TasWikiPaths {

	private static final Logger logger = LoggerFactory.getLogger(TasWikiPaths.class);

	private static volatile Path dataDir;

	public TasWikiPaths(@Value("${taswiki.data-dir}") String dataDirSetting) throws IOException {
		Path dir = Paths.get(dataDirSetting).toAbsolutePath().normalize();
		Files.createDirectories(dir.resolve("temp"));
		Files.createDirectories(dir.resolve("real"));
		dataDir = dir;
		logger.info("데이터 폴더: {}", dir);
	}

	/** 위키 저장 전 임시 첨부·이미지 (주소 /resource/temp) */
	public static String tempRoot() {
		return root().resolve("temp").toString();
	}

	/** 저장된 첨부·이미지·프로필 사진·공간 로고 (주소 /resource/real) */
	public static String realRoot() {
		return root().resolve("real").toString();
	}

	/** 방문자 수 기록 파일 */
	public static File visitCacheFile() {
		return root().resolve("visitCountInfo.dat").toFile();
	}

	private static Path root() {
		Path dir = dataDir;
		if (dir == null) {
			throw new IllegalStateException("데이터 폴더가 아직 정해지지 않았습니다(taswiki.data-dir)");
		}
		return dir;
	}
}
