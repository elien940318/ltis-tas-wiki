/**
 * @FileName  : InstallProperty.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 25. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : config.properties를 쓴다. 라이선스 키 화면(PatchController)이 쓴다(R-028에서 정리).
 */
package com.ltis.taswiki.install;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Properties;
import java.util.Set;

import com.ltis.taswiki.web.system.SystemConst;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * @author yion
 *
 */
public class InstallPropertyUtil {
	
	Logger logger = LoggerFactory.getLogger(this.getClass());
	

	/**
	 * config.properties 파일을 생성 한다. 
	 * @param mailUserId
	 * @param mailUserKey
	 * @param siteDomain
	 * @param configPath
	 * @return
	 */
	public int CreateCionfigProperties(String mailUserId, String mailUserKey, String siteDomain, String configPath) {

		int result = 0;

		Properties prop = null;
		try {
			prop = new Properties();

			prop.setProperty("we.email", mailUserId);
			prop.setProperty("server.domain", SystemConst.SERVER_DOMAIN);
			prop.setProperty("we.active.key", mailUserKey);
			prop.setProperty("file.maxSize", "10");
			prop.setProperty("we.domain", siteDomain);

			File file = new File(configPath);

			// File file = new File(svcPath);
			logger.debug("file : " + file.toString());

			logger.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
			logger.info("✚ System create config properties in " + configPath
					+ " Start !");
			logger.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

			// 파일을 생성한다.
			prop.store(new FileOutputStream(configPath + "/config.properties"), null);

			Set<Object> keySet = prop.keySet();
			Iterator<Object> iterator = keySet.iterator();

			while (iterator.hasNext()) {
				String key = (String) iterator.next();
				logger.info("##Property Key : " + key);
			}

			logger.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
			logger.info("✚ System create config properties in " + configPath	+ " Finish !");
			logger.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

			// 정상적으로 처리 되었을때 return 되는 값 입니다.
			result = 1;

		} catch (IOException ex) {
			result = -1;
			ex.printStackTrace();
		}

		return result;

	}

}
