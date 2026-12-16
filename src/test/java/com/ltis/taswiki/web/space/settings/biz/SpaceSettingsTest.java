package com.ltis.taswiki.web.space.settings.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.Collections;

import javax.imageio.ImageIO;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.space.settings.biz.SpaceSettingsBIZ;
import com.ltis.taswiki.web.space.settings.biz.dao.vo.SpaceForm;

/** 공간 만들기·설정 입력 검사, 로고 검사, 주소·검색 패턴 (36-space-manage-screens) */
public class SpaceSettingsTest {

	private static SpaceForm form(String view, String edit) {
		SpaceForm f = new SpaceForm();
		f.setName("  개발팀  ");
		f.setDescription(" 설명 ");
		f.setViewPrivacy(view);
		f.setEditPrivacy(edit);
		f.setViewGroups(Arrays.asList(1, 2, 1));
		f.setViewUsers(Arrays.asList(5));
		f.setEditGroups(Arrays.asList(3));
		f.setEditUsers(Arrays.asList(6, 6));
		return f;
	}

	private static void assertBadRequest(SpaceForm f) {
		try {
			f.normalize();
			fail("400이어야 한다");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}

	@Test
	public void 이름_설명은_앞뒤_공백을_빼고_길이를_검사한다() {
		SpaceForm f = form("ALLGROUP", "ALLGROUP").normalize();
		assertEquals("개발팀", f.getName());
		assertEquals("설명", f.getDescription());

		SpaceForm blank = form("ALLGROUP", "ALLGROUP");
		blank.setName("   ");
		assertBadRequest(blank);

		SpaceForm longName = form("ALLGROUP", "ALLGROUP");
		longName.setName(String.join("", Collections.nCopies(SpaceForm.NAME_MAX + 1, "가")));
		assertBadRequest(longName);

		SpaceForm longDesc = form("ALLGROUP", "ALLGROUP");
		longDesc.setDescription(String.join("", Collections.nCopies(SpaceForm.DESC_MAX + 1, "a")));
		assertBadRequest(longDesc);
	}

	@Test
	public void 공개_범위는_세_가지만() {
		assertBadRequest(form("EVERYONE", "ALLGROUP"));
		assertBadRequest(form("ALLGROUP", null));
	}

	@Test
	public void 공개_범위에_맞지_않는_목록은_비운다() {
		SpaceForm all = form("ALLGROUP", "ALLGROUP").normalize();
		assertTrue(all.getViewGroups().isEmpty());
		assertTrue(all.getViewUsers().isEmpty());

		SpaceForm user = form("USER", "USER").normalize();
		assertTrue(user.getViewGroups().isEmpty());
		assertEquals(Arrays.asList(5), user.getViewUsers());
		assertEquals(Arrays.asList(6), user.getEditUsers()); // 중복 제거

		// 그룹 공개는 그룹과 회원(가입·초대로 들어온 회원)을 둘 다 둔다(36 사용자 결정)
		SpaceForm group = form("GROUP", "GROUP").normalize();
		assertEquals(Arrays.asList(1, 2), group.getViewGroups());
		assertEquals(Arrays.asList(5), group.getViewUsers());
		assertEquals(Arrays.asList(3), group.getEditGroups());
	}

	@Test
	public void 번호가_0_이하이면_400() {
		SpaceForm f = form("GROUP", "ALLGROUP");
		f.setViewGroups(Arrays.asList(1, 0));
		assertBadRequest(f);
	}

	@Test
	public void 대시보드_공개는_값이_없으면_공개() {
		SpaceForm f = form("ALLGROUP", "ALLGROUP");
		assertEquals("Y", f.exposedFlag());
		f.setExposed(false);
		assertEquals("N", f.exposedFlag());
	}

	private static byte[] png() throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), "png", out);
		return out.toByteArray();
	}

	private static void assertLogoRejected(String name, byte[] bytes) {
		try {
			SpaceSettingsBIZ.Logo.check(name, bytes);
			fail("400이어야 한다");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}

	@Test
	public void 로고는_실제_그림만_받는다() throws Exception {
		SpaceSettingsBIZ.Logo logo = SpaceSettingsBIZ.Logo.check("Logo.PNG", png());
		assertEquals("png", logo.ext);
		assertEquals(3, logo.width);
		assertEquals(2, logo.height);

		assertLogoRejected("page.html", png()); // 확장자
		assertLogoRejected("fake.png", "<html><script>alert(1)</script></html>".getBytes("UTF-8")); // 그림이 아님
		assertLogoRejected("empty.png", new byte[0]);
		assertLogoRejected("big.png", new byte[(int) SpaceSettingsBIZ.LOGO_MAX_BYTES + 1]);
	}

	/**
	 * 메모리 한도(기본 10KB)를 넘어 디스크에 쓰인 업로드도 바이트로 읽힌다(37).
	 * commons-io가 commons-fileupload 1.5와 맞지 않으면(1.4) 여기서 NoSuchMethodError가 난다.
	 */
	@Test
	public void 디스크에_쓰인_큰_업로드도_바이트로_읽힌다() throws Exception {
		java.io.File dir = java.nio.file.Files.createTempDirectory("upload37").toFile();
		try {
			org.apache.commons.fileupload.disk.DiskFileItem item = new org.apache.commons.fileupload.disk.DiskFileItem(
					"file", "image/png", false, "logo.png", 0, dir);
			byte[] body = new byte[20 * 1024];
			Arrays.fill(body, (byte) 7);
			try (java.io.OutputStream out = item.getOutputStream()) {
				out.write(body);
			}
			assertTrue("디스크에 써야 한다", !item.isInMemory());
			byte[] read = new org.springframework.web.multipart.commons.CommonsMultipartFile(item).getBytes();
			assertTrue(Arrays.equals(body, read));
			item.delete();
		} finally {
			dir.delete();
		}
	}

	@Test
	public void 로고_주소와_검색_패턴() {
		assertNull(SpaceSettingsBIZ.logoUrl(null, null));
		assertEquals("/resource/real/space/3/a.png", SpaceSettingsBIZ.logoUrl("/space/3", "a.png"));
		assertEquals("%100\\%%", SpaceSettingsBIZ.likePattern("100%"));
		assertEquals("%a\\_b%", SpaceSettingsBIZ.likePattern("a_b"));
	}
}
