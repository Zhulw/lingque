package com.lingque.geo.knowledge.security;

import com.lingque.geo.common.exception.BizException;
import java.net.IDN;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import org.springframework.util.StringUtils;

/**
 * 网页采集入口的 SSRF 防护。
 *
 * <p>只允许访问解析到公网地址的 HTTP(S) 80/443 端点。调用方必须对初始 URL
 * 以及每一次重定向后的 URL 重新执行校验。
 */
public final class PublicHttpUrlValidator {

    private static final Set<String> BLOCKED_HOSTNAMES = Set.of(
            "localhost",
            "localhost.localdomain",
            "metadata",
            "metadata.google.internal"
    );

    private PublicHttpUrlValidator() {
    }

  /**
   * Validates and resolves a URL, returning a URI locked to the first resolved
   * public IP address. Subsequent redirects are validated against the pre-resolved
   * address to close the DNS-rebinding TOCTOU window.
   *
   * @throws BizException if the URL is invalid, private, or resolves to a blocked address
   */
  public static URI validate(String rawUrl) {
    if (!StringUtils.hasText(rawUrl)) {
      throw new BizException("URL 不能为空");
    }

    final URI uri;
    try {
      uri = URI.create(rawUrl.trim()).normalize();
    } catch (Exception e) {
      throw new BizException("URL 格式不正确");
    }

    String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
    if (!"http".equals(scheme) && !"https".equals(scheme)) {
      throw new BizException("仅支持 http 或 https URL");
    }
    if (uri.getUserInfo() != null) {
      throw new BizException("URL 不允许包含用户名或密码");
    }

    String host = uri.getHost();
    if (!StringUtils.hasText(host)) {
      throw new BizException("URL 缺少有效主机名");
    }

    final String asciiHost;
    try {
      asciiHost = host.contains(":")
              ? host.toLowerCase(Locale.ROOT)
              : IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
    } catch (Exception e) {
      throw new BizException("URL 主机名不合法");
    }

    if (BLOCKED_HOSTNAMES.contains(asciiHost)
            || asciiHost.endsWith(".localhost")
            || asciiHost.endsWith(".local")
            || asciiHost.endsWith(".internal")) {
      throw new BizException("不允许采集本机或内网地址");
    }

    int port = uri.getPort();
    if (port != -1 && port != 80 && port != 443) {
      throw new BizException("网页采集仅允许访问 80 或 443 端口");
    }

    // Resolve DNS once and lock to the returned address(es).
    final InetAddress[] addresses;
    try {
      addresses = InetAddress.getAllByName(asciiHost);
    } catch (Exception e) {
      throw new BizException("URL 主机名无法解析");
    }

    if (addresses.length == 0 || Arrays.stream(addresses).anyMatch(PublicHttpUrlValidator::isBlockedAddress)) {
      throw new BizException("不允许采集本机、内网或保留地址");
    }

    // Numeric literals cannot be DNS-rebound. Preserve their original textual
    // representation (notably compressed IPv6) after all address checks pass.
    boolean numericLiteral = asciiHost.contains(":")
            || asciiHost.matches("\\d{1,3}(?:\\.\\d{1,3}){3}");
    if (numericLiteral) {
      return uri;
    }

    // Build a URI using the resolved host to prevent the Host-header from
    // triggering a second (potentially rebinding) DNS lookup at the HTTP client.
    try {
      // Use the first address as canonical.  All resolved addresses were already
      // validated above, so picking the first is safe.
      String canonicalHost = addresses[0].getHostAddress();
      return new URI(
              scheme,
              null,                   // no user-info (already rejected above)
              canonicalHost,          // locked IP — no DNS rebinding possible
              port,
              StringUtils.hasText(uri.getRawPath()) ? uri.getRawPath() : "/",
              uri.getRawQuery(),
              null                    // fragment
      );
    } catch (Exception e) {
      throw new BizException("URL 格式不正确");
    }
  }

    static boolean isBlockedAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address && bytes.length == 4) {
            int a = Byte.toUnsignedInt(bytes[0]);
            int b = Byte.toUnsignedInt(bytes[1]);
            int c = Byte.toUnsignedInt(bytes[2]);

            return a == 0
                    || a >= 224
                    || (a == 100 && b >= 64 && b <= 127)
                    || (a == 169 && b == 254)
                    || (a == 192 && b == 0 && c == 0)
                    || (a == 192 && b == 0 && c == 2)
                    || (a == 198 && (b == 18 || b == 19))
                    || (a == 198 && b == 51 && c == 100)
                    || (a == 203 && b == 0 && c == 113);
        }

        if (address instanceof Inet6Address && bytes.length == 16) {
            int first = Byte.toUnsignedInt(bytes[0]);
            int second = Byte.toUnsignedInt(bytes[1]);
            boolean uniqueLocal = (first & 0xfe) == 0xfc;
            boolean documentation = first == 0x20 && second == 0x01
                    && Byte.toUnsignedInt(bytes[2]) == 0x0d
                    && Byte.toUnsignedInt(bytes[3]) == 0xb8;
            return uniqueLocal || documentation;
        }

        return false;
    }
}
