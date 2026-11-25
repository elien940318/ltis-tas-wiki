package com.ltis.taswiki.api;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import javax.imageio.ImageIO;

/**
 * 올린 그림 검사(36 공간 로고에서 빼냄, 40 프로필 사진): 확장자 png·jpg·jpeg·gif, 2MB까지, 실제 그림(ImageIO가 읽음). 아니면 400.
 * 확장자만 믿지 않고 내용을 읽어 본다(그림이 아닌 파일을 그림 주소로 내려 주지 않게).
 */
public final class UploadedImage {

	public static final long MAX_BYTES = 2L * 1024 * 1024;
	public static final Set<String> EXTS = new HashSet<String>(Arrays.asList("png", "jpg", "jpeg", "gif"));

	public final String ext;
	public final int width;
	public final int height;

	private UploadedImage(String ext, int width, int height) {
		this.ext = ext;
		this.width = width;
		this.height = height;
	}

	/** label은 안내 문장의 주어(로고·사진) */
	public static UploadedImage check(String label, String fileName, byte[] bytes) {
		String n = fileName == null ? "" : fileName;
		int dot = n.lastIndexOf('.');
		String ext = dot < 0 ? "" : n.substring(dot + 1).toLowerCase(Locale.ROOT);
		if (!EXTS.contains(ext)) {
			throw ApiException.badRequest(label + "는 png, jpg, jpeg, gif 그림만 올릴 수 있습니다.");
		}
		if (bytes == null || bytes.length == 0) {
			throw ApiException.badRequest("파일이 비어 있습니다.");
		}
		if (bytes.length > MAX_BYTES) {
			throw ApiException.badRequest(label + "는 2MB까지 올릴 수 있습니다.");
		}
		BufferedImage image;
		try {
			image = ImageIO.read(new ByteArrayInputStream(bytes));
		} catch (IOException e) {
			image = null;
		}
		if (image == null) {
			throw ApiException.badRequest("그림 파일이 아닙니다.");
		}
		return new UploadedImage(ext, image.getWidth(), image.getHeight());
	}
}
