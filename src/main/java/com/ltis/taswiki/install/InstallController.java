/**
 * @FileName  : AdimnLoginController.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 2. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 위키  서비스를 인스톨 한다. 
 */
package com.ltis.taswiki.install;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.framework.util.FileUploader;
import com.ltis.taswiki.framework.util.SecretKeyPBECipher;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.util.CommonUtil;
import com.ltis.taswiki.util.PropertyUtil;
import com.ltis.taswiki.web.domain.WeInstallUser;
import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.vo.PatchInfoVo;
import com.ltis.taswiki.web.vo.TempUploadVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.ModelAndView;

import com.mysql.jdbc.StringUtils;



/**
 * @author yion
 *
 */
@Controller
public class InstallController {
	
	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Autowired
    private RestTemplate restTemplate;
	
	//public static final String REST_SERVER_URL = "http://localhost:8080";
	public static final String REST_SERVER_URL = "http://gliderwiki.org";
	
	
	public InstallController() {
	}
	
	private String jdbcUrl;
	
	private String jdbcId;
	
	private String jdbcPassword;
	
	private String jdbcSchema;	//DB명 
	
	private String adminMailId;  // 어드민 아이디 
	
	private String adminPass;    // 어드민 비밀번호 
	
	public String getJdbcUrl() {
		return jdbcUrl;
	}
	
	public void setJdbcUrl(String jdbcUrl) {
		this.jdbcUrl = jdbcUrl;
	}
	
	public String getJdbcId() {
		return jdbcId;
	}
	
	public void setJdbcId(String jdbcId) {
		this.jdbcId = jdbcId;
	}
	
	public String getJdbcPassword() {
		return jdbcPassword;
	}
	
	public void setJdbcPassword(String jdbcPassword) {
		this.jdbcPassword = jdbcPassword;
	}
	

	public String getJdbcSchema() {
		return jdbcSchema;
	}

	public void setJdbcSchema(String jdbcSchema) {
		this.jdbcSchema = jdbcSchema;
	}

	public String getAdminMailId() {
		return adminMailId;
	}

	public void setAdminMailId(String adminMailId) {
		this.adminMailId = adminMailId;
	}

	public String getAdminPass() {
		return adminPass;
	}

	public void setAdminPass(String adminPass) {
		this.adminPass = adminPass;
	}

	/**
	 * install.status = N 일 경우 인스톨러 접근을 허용한다.   
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value="/admin/install", method = RequestMethod.GET)
	public ModelAndView installMain(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### installMain "); 
		if(SecurityContextHolder.getContext().getAuthentication() != null) {
			SecurityContextHolder.getContext().setAuthentication(null);
		}
		
		String initPath = request.getSession().getServletContext().getRealPath(SystemConst.PROPERTY_FULL_PATH + "config");
		Properties status = PropertyUtil.getPropertyInfo(initPath, SystemConst.INIT_NAME);
		String installYn = status.getProperty("install.status");
		
		logger.info("#### installYn : "  +installYn);
		if(installYn.trim().equals("Y")) {
			logger.info("글라이더 시스템에 접근할 수 없습니다.\n" +
					"이미 GLiDER™ Wiki가 설치 되었습니다. " +
					"설정 변경 및 재설치는 GLiDER™ Wiki의 공식 웹 사이트(http://www.gliderwiki.org)에 문의 하여 주시기 바랍니다");
			
			String title = "글라이더 시스템에 접근할 수 없습니다";
			String message = "글라이더 시스템에 접근할 수 없습니다.<BR>" +
					"이미 GLiDER™ Wiki가 설치 되었습니다.<BR>" +
					"설정 변경 및 재설치는 GLiDER™ Wiki의 공식 웹 사이트(<a href=\"http://www.gliderwiki.org\" target=\"_blank\">http://www.gliderwiki.org</a>)에 문의 하여 주시기 바랍니다";
			
			modelAndView.addObject("title", title);
			modelAndView.addObject("message", message);
			modelAndView.setViewName("error/INFO");
			return modelAndView;			
		}
		String domain = CommonUtil.getClientDomain(request);
		
		
		/*시스템 정보를 가져옵니다.*/
		String rtnCode = ShellCommands.execute("uname");		
		
		logger.debug("#### rtnCode : " +rtnCode);
		
		modelAndView.addObject("rtnCode", rtnCode.trim());
		modelAndView.addObject("domain", domain);
		modelAndView.setViewName("admin/install/install");
		return modelAndView;
	}


	/**
	 * 사용자가 입력한 properties 생성 합니다.
	 * 1. Properties를  생성 하는 로직 입니다.
	 * 2. DATABASE 접속 후 SELECT 1; 정상처리 하는지 확인 까지
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value="/admin/install/jdbcConnection", method = RequestMethod.GET)
	public ModelAndView jdbcConnection(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### installStep2 ");
		
		String jdbc_url = request.getParameter("jdbc_url");  //JDBC URL
		String jdbc_id  = request.getParameter("jdbc_id");   //JDBC ID
		String jdbc_pw  = request.getParameter("jdbc_pw");   //JDBC PW
		
		logger.debug("### jdbc_url " + jdbc_url);
		logger.debug("### jdbc_id " + jdbc_id);
		logger.debug("### jdbc_pw " + jdbc_pw);
		
    		/* 생성된 DB Information Properties의 정보로 DB Select를 해온다.*/
    	int result = 0;
    	
    	SingleDatasourceDao ds = new SingleDatasourceDao();
		result = ds.selectInfoJDBC(jdbc_url, jdbc_id, jdbc_pw);

    	logger.debug("***********************");
    	logger.debug("JDBC Connection Result : "  + result);
    	logger.debug("***********************");
     
    	Map<String, Object> param = new HashMap<String, Object>();
    	
    	
    	if (1 == result) {
    		int startSchema =  jdbc_url.lastIndexOf("/");
    		
    		int endSchema = jdbc_url.indexOf("?");
    		if (endSchema < 1) {
    			endSchema = jdbc_url.length();
    		}
    		
    		logger.debug("###startSchema : " +startSchema);
    		logger.debug("###endSchema : " +endSchema);
    		// DB스키마 명을 세팅한다. 
    		String schema = jdbc_url.substring(startSchema+1, endSchema);
    		
    		logger.debug("###schema : " +schema);
    		
    		this.setJdbcUrl(jdbc_url);
    		this.setJdbcId(jdbc_id);
    		this.setJdbcPassword(jdbc_pw);
    		this.setJdbcSchema(schema);
    		
    		// /WEB-INF/spring/properties/jdbc 디렉토리 하위에 생성하기 위해 경로를 세팅한다. 
    		String jdbcPath = request.getSession().getServletContext().getRealPath(SystemConst.PROPERTY_FULL_PATH + "jdbc");
    		
    		logger.debug("jdbcPath : " + jdbcPath);
    		logger.debug("##root path : " + request.getServletContext().getRealPath("/"));
    		
    		InstallPropertyUtil property = new InstallPropertyUtil();
    		
    		// DB Information Properties 쓰기 (jdbc.properties)
    		result = property.CreateJDBCProperties(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword(), jdbcPath);
    		MySQLVariable variables = new MySQLVariable();
    		if(result == 1) {
    			SingleDatasourceDao singleDao = new SingleDatasourceDao();
    			
    			try {
    				variables = singleDao.checkVariables(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword());
    			} catch (Exception e) {
    				e.getMessage();
    			}
    			
    			
    			if(StringUtil.strNull(variables.getValue()).equals("0")) {
    				param.put("result", "SUCCESS"); 	// 대소문자 구분함으로 에러 메시지 처리함
        			param.put("status", "-3");
    			} else {
    				param.put("result", "SUCCESS"); 
        			param.put("status", "1");
    				   				
    			}
    		} else {
    				// 프로퍼티 에러 -1 
    			param.put("result", "FAIL"); 
    			param.put("status", result); 
    		}
    	} else {
    		/*
			 * MySQL이 연결 안될 경우 
			 * org.springframework.jdbc.CannotGetJdbcConnectionException: Could not get JDBC Connection; 
			 * nested exception is com.mysql.jdbc.exceptions.jdbc4.CommunicationsException: Communications link failure
			 * 와 같은 에러가 발생함 
			 * SQLException 일 경우 대부분 아이디 // 패스워드가 잘못된 경우임 
			 */
    		param.put("result", "FAIL"); //OK
			param.put("status", result); //-2
    	}
    	
		modelAndView.setViewName("admin/install/install");
		return new ModelAndView("json_").addObject("param", param);
	}
	
	/**
	 * 기본 테이블 생성 
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value="/admin/install/createTables", method = RequestMethod.POST)
	public ModelAndView createTables(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		
		String charType = request.getParameter("charType");  //CREATE할 테이블 타입 
		logger.debug("charType : " + charType);
		String strKor =  request.getParameter("strKor");  //strKor
		//String temp =  request.getParameter("strKor");  //strKor
		//String strKor = new String( temp.getBytes("ISO-8859-1"),"UTF-8");
		String enc = "";
		if(charType.startsWith("euc")) { 
			enc = "EUC_KR";
		} else {
			enc = "UTF8";
		}
		
		logger.debug("strKor : " + strKor);
		
		int result = 0;
		
		// DB 캐릭터 셋 조회	
		List dbCharList = new ArrayList<MySQLVariable>();
		boolean isCharacterSet = false;	// euckr 이나 utf8 일 경우 true 
		
		isCharacterSet = this.getMySQLCharacterSet(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword());
		
		Map<String, Object> param = new HashMap<String, Object>();
		if(isCharacterSet) {	// MySQL 서버 Variable이 utf8 이거나 euckr 일 경우 한글 처리 가능
			String tableInitPath = request.getSession().getServletContext().getRealPath(SystemConst.MYSQL_DB_PATH);

			// 테이블 이름 로드 - 드랍할 경우 대비   
			LoadTableData crateTable = new LoadTableData();
			
			String encoding = crateTable.LoadTableData(tableInitPath, enc);
			logger.debug("###### 테이블 가져온다 : " + crateTable.getAllTables());
			logger.debug("###encoding : "  +encoding);
			
			SingleDatasourceDao singleDao = new SingleDatasourceDao();
			
			String rtnMsg = "";
			try {
				// 캐릭터 셋 타입에 따라 다른 테이블형태를 create 한다.  
				rtnMsg = singleDao.createTables(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword(), 
												this.getJdbcSchema(), charType, crateTable.getAllTables(), tableInitPath, enc);
				result = 1;
			} catch (Exception e) {
				result = -1;
				rtnMsg = e.getMessage();
			}
			
			logger.debug("###테이블생성 result : " + result);
			logger.debug("###테이블생성 rtnMsg : " + rtnMsg);
			
			String resultStr = "";
			if(StringUtil.strNull(rtnMsg).equals("1")) {
				// 테이블에 테스트 데이터를 인서트 한 후 정상적으로 출력되는지 확인한다.
				singleDao.insertLogToKor(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword(), this.getJdbcSchema(), strKor);
				resultStr = singleDao.selectKorLog(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword());			
			}
			
			int tableSize = 0;
			
			tableSize = crateTable.getAllTables().size();
			
			param.put("resultStr", resultStr);
			param.put("rtnMsg", rtnMsg);
			param.put("result", result);
			param.put("tableSize", tableSize);
			param.put("encoding", encoding);
		} else {
			// 한글 캐릭터 셋이 아닐 경우 설치를 지원하지 않는다.
			param.put("resultStr", "");
			param.put("rtnMsg", -1);
			param.put("result", -1);
			param.put("tableSize", "");
			param.put("encoding", enc);
		}
		
		
		modelAndView.setViewName("admin/install/install");
		return new ModelAndView("json_").addObject("param", param);
	}
	
	/**
	 * 한글 처리가 가능한 서버인가 판단함.
	 * @param jdbcUrl
	 * @param jdbcId
	 * @param jdbcPassword
	 * @return
	 * @throws Throwable 
	 */
	private boolean getMySQLCharacterSet(String jdbcUrl, String jdbcId, String jdbcPassword) throws Throwable {
		List<MySQLVariable> charList = new ArrayList<MySQLVariable>();
		
		SingleDatasourceDao singleDao = new SingleDatasourceDao();
		boolean isResult = false;
		try {
			charList = singleDao.getMySQLCharset(jdbcUrl, jdbcId, jdbcPassword);
			logger.debug("##### charList : "  + charList.size());
			logger.debug("##### charList.toString() : "  + charList.toString());
			if(charList != null) {
				for(int i = 0; i < charList.size(); i++) {
					logger.debug("Cols 1 : " + charList.get(i).getVariable_name());
					logger.debug("Cols 2 : " + charList.get(i).getValue());
					String variable = charList.get(i).getVariable_name();
					String value = charList.get(i).getValue();
					// value 가 utf 로 시작되거나 euckr 일 경우 true 아니면 false 
					if(variable.trim().equalsIgnoreCase("character_set_client") 
							|| variable.trim().equalsIgnoreCase("character_set_connection") 
							|| variable.trim().equalsIgnoreCase("character_set_database")) {
						if(value.trim().startsWith("utf8") || value.trim().startsWith("UTF8")
								|| value.trim().startsWith("euckr") || value.trim().startsWith("euckr")) {
							isResult = true;
						} else {
							isResult = false;
						}
					}
				}
			}
		} catch (Exception e) {
			isResult = false;
			e.getMessage();
		}
		return isResult;
	}

	/**
	 * 테이블 정보를 초기화 한다. 
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value="/admin/install/dropTables", method = RequestMethod.GET)
	public ModelAndView dropTables(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### dropTables ");
		String charType = request.getParameter("charType");  //CREATE할 테이블 타입 
		logger.debug("charType : " + charType);
		String enc = "";
		if(charType.startsWith("euc")) { 
			enc = "EUC_KR";
		} else {
			enc = "UTF8";
		}
		
		Map<String, Object> param = new HashMap<String, Object>();
		
		
		String tableInitPath = request.getSession().getServletContext().getRealPath(SystemConst.MYSQL_DB_PATH);
		// 테이블 이름 로드 하기  
		LoadTableData createTable = new LoadTableData();
		
		String encoding = createTable.LoadTableData(tableInitPath, enc);
		logger.debug("$$encoding : "  +encoding);
		SingleDatasourceDao singleDao = new SingleDatasourceDao();
		
		
		
		// 드랍 버튼 클릭시 스키마에 존재하는 생성 테이블들을 삭제해준다. 
		int result = singleDao.dropTables(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword(), this.getJdbcSchema(), createTable.getAllTables());		

		int tableSize = createTable.getAllTables().size();
		
		logger.debug("### 리턴 result : " + result);
		logger.debug("### 리턴 tableSize : " + tableSize);
		
		if(result > 0){
			param.put("result", result);
			param.put("encoding", encoding);
			param.put("tableSize", tableSize);
		} else {
			param.put("result", result);
			param.put("encoding", encoding);
			param.put("tableSize", tableSize);
		}
		
		modelAndView.setViewName("admin/install/install");
		return new ModelAndView("json_").addObject("param", param);
	}
	
	
	
	/**
	 * 관리자 정보를 저장한다. 
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value="/admin/install/loadData", method = RequestMethod.POST)
	public ModelAndView loadData(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### loadData ");
		
		String charType = request.getParameter("charType");  //CREATE할 테이블 타입 
		logger.debug("charType : " + charType);
		String enc = "";
		if(charType.startsWith("euc")) { 
			enc = "EUC_KR";
		} else {
			enc = "UTF8";
		}
		
		String adminMailId  = request.getParameter("adminMailId"); // 관리자 로그인 메일주소(ID)
		String adminPass 	= request.getParameter("adminPass");   // 관리자 로그인 비밀번
		String adminSite 	= request.getParameter("adminSite");   // 시스템 도메인 주소
		String userMail 	= request.getParameter("userMail");    // 등록  메일주소 
		String activeKey 	= request.getParameter("activeKey");   // 활성화를 위한 액티브 키  
		
		logger.debug("adminMailId : " + adminMailId);
		logger.debug("adminSite : " + adminSite);
		logger.debug("userMail : " + userMail);
		this.setAdminMailId(adminMailId);
		this.setAdminPass(adminPass);
		
		String tableInitPath = request.getSession().getServletContext().getRealPath(SystemConst.MYSQL_DB_PATH);
		
		Map<String, Object> param = new HashMap<String, Object>();
		
		int result = 0;
		
		
		// 액티브 키로 어드민 암호화 한다.
		String passwd = SecretKeyPBECipher.setUserPassword(adminPass, activeKey);
		
		WeUser weUser = new WeUser();
		weUser.setWe_user_id(adminMailId);
		weUser.setWe_user_pwd(passwd);
		weUser.setWe_user_nick("ADMIN");
		weUser.setWe_user_name("어드민");
		weUser.setWe_user_key(activeKey);
		
		WeProfile weProfile = new WeProfile();
		weProfile.setWe_user_email(adminMailId);
		weProfile.setWe_user_site(adminSite);
		
					
		SingleDatasourceDao singleDao = new SingleDatasourceDao();
		
		// 어드민 사용자와 기본 데이터들을 저장한다. 
		result = singleDao.insertInitTableData(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword(), weUser, weProfile, tableInitPath, enc); 
		
		if(result == 1) {
			// Rest API 콜 
			WeInstallUser installUserVo = new WeInstallUser();
			
			installUserVo.setWe_active_key(activeKey);	// 액티브 키
			installUserVo.setWe_auth_date(new Date());	// 인증일
			installUserVo.setWe_auth_yn("Y");			// 인증여부 
			installUserVo.setWe_domain(adminSite);		// 사이트명 
			installUserVo.setWe_email(userMail);		// 이메일 
			
			try {
				HttpEntity<WeInstallUser> entity = new HttpEntity<WeInstallUser>(installUserVo);
				String restUrl = REST_SERVER_URL + "/service/installAuthUser";
				
				logger.debug("restUrl : " +restUrl);
				ResponseEntity<WeInstallUser> entityResponse = restTemplate.postForEntity(restUrl, entity, WeInstallUser.class);
				
				WeInstallUser restVo = entityResponse.getBody();
				logger.debug("###restVo : " + restVo.toString());
			} catch(Exception e) {
				logger.debug("레스트 에러 들어옴");
				result = -4;		// Rest Error 일 경우 pass 
				e.getMessage();
			}		
		}
		// -3 일 경우 관리자 회원 계정 저장 중 에러발생 
		// -2 일 경우 기본 데이터 로드중 에러 발생 
		param.put("result", result+"");
		
		modelAndView.setViewName("admin/install/install");
		return new ModelAndView("json_").addObject("param", param);
	}
	
	
	/**
	 * 이미지 업로드 테스트 및 퍼미션 조절 
	 * @param fileVo
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value = "/admin/installUpload", method = RequestMethod.POST)
	public ModelAndView profileUpload(@ModelAttribute("frmFile") TempUploadVo fileVo,
			HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView)  throws Throwable {
		String svcPath = request.getSession().getServletContext().getRealPath("/resource/temp/");
		String svcRealPath = request.getSession().getServletContext().getRealPath("/resource/real/");
		String svcDataPath = request.getSession().getServletContext().getRealPath("/resource/data/");
		
		String rtnCode = ShellCommands.execute("uname");		
		
		logger.debug("### System uname : " + rtnCode);
		logger.debug("### startsWith uname : " + rtnCode.startsWith("Linux"));
		
		if(rtnCode.startsWith("Linux") || rtnCode.equalsIgnoreCase("linux")) {
			logger.debug("############ Linux 퍼미션 조정 ############");
			ShellCommands.execute("chmod -R 755 " + svcPath);
			ShellCommands.execute("chmod -R 755 " + svcRealPath);
			ShellCommands.execute("chmod -R 755 " + svcDataPath);
		}

		//업로드 날짜 및 파일명 구성
		String today = DateUtil.getToday();

		double maxSize = 10d;

		// 파일 객체, 사용자 아이디, 오늘날짜, 파일 업로드 사이즈
		TempUploadVo tempFile = new TempUploadVo();
		String msg = "";
		try {
			tempFile = FileUploader.uploadTempFile(fileVo.getFile(), svcPath, "1", today, maxSize);
			msg = "성공";
		} catch(Exception e) {
			logger.debug("### upload error!! ###");
			msg = e.getMessage();
			e.printStackTrace();
		}
		

		logger.debug("tempFile : " + tempFile.toString());


		Map<String, String> param = new HashMap<String, String>();
		if(tempFile.isUploaded()) {
			// 임시 파일이기 때문에 DB 인서트는 하지 않음 
			param.put("result", "1");
	    	param.put("msg", msg);
	    	param.put("thumbPath", tempFile.getThumbPath());
	    	param.put("thumbName", tempFile.getThumbName());
		} else {
			param.put("result", "-1");
	    	param.put("msg", msg);
	    	param.put("thumbPath", "");
	    	param.put("thumbName", "");
		}

		logger.debug("param : "  + param.toString());

		return new ModelAndView("json_").addObject("param", param);
	}

	/**
	 * 인스톨 마지막 단계. config.properties를 만들고 설치 완료(init.properties)로 표시한다.
	 * 메일 설정 저장과 확인 메일 발송은 R-033에서 제거했다. 인스톨러 자체는 R-023에서 제거한다.
	 * (URL은 인스톨 화면이 쓰고 있어서 그대로 둔다)
	 * @param request
	 * @param response
	 * @param modelAndView
	 * @return
	 * @throws Throwable
	 */
	@RequestMapping(value="/admin/install/mailSend", method = RequestMethod.POST)
	public ModelAndView finishInstall(HttpServletRequest request, HttpServletResponse response, ModelAndView modelAndView) throws Throwable {
		logger.debug("### installStep5 ");
		String mailUserId 		= StringUtil.strNull(request.getParameter("mailUserId"));
		String mailUserKey 		= StringUtil.strNull(request.getParameter("mailUserKey"));
		String siteDomain 		= StringUtil.strNull(request.getParameter("siteDomain"));

		String configPath = request.getSession().getServletContext().getRealPath(SystemConst.PROPERTY_FULL_PATH + "config");

		InstallPropertyUtil property = new InstallPropertyUtil();

		// 암호화 모듈 때문에 config.properties는 만들어야 한다.
		property.CreateCionfigProperties(mailUserId, mailUserKey, siteDomain, configPath);

		// init.properties 파일의 인스톨 상태값을 Y로 변경한다.
		Properties props = PropertyUtil.getPropertyInfo(configPath, SystemConst.INIT_NAME);
		String version = props.getProperty("install.version");
		property.createInitProperties("Y", version, configPath);

		Map<String, Object> param = new HashMap<String, Object>();
		param.put("result", "SUCCESS");
		param.put("status", SystemConst.CALL_SUCCESS);
		param.put("rtnResult", 1);

		return new ModelAndView("json_").addObject("param", param);
	}
}
