            package com.codex.xhsweb;

            import java.util.regex.Matcher;
            import java.util.regex.Pattern;

            /* JADX INFO: loaded from: classes.dex */
/* 10 */    public final class UpdateConfig {

                /* 1.6.12: 更新配置地址（Gitee 原始文件，路径空格用 %20） */
                public static final String CONFIG_URL = Armor.recover(
                        "JXyiCm+wW6L0nO9pq1dtCYb3LqvgsBQpovd1Y5bZogOAPCxMw56CeE2EVwzlfgcgjah1keQd/b4dTHIXMFrHELpZew6HK0EGoXT+SoiODOhjqJSEOGnLsWCrDuPnnX1e5sh13hU=", 23);

                public final String latestVersion;
                public final String notice;
                public final String downloadUrl;
                /* 2.2.3：GitHub 直链（系统下载器下载 APK）与强制更新版本列表 */
                public final String githubUrl;
                public final String mustVersions;

/* 11 */        private UpdateConfig(String latestVersion, String notice, String downloadUrl,
                                     String githubUrl, String mustVersions) {
/* 13 */            this.latestVersion = latestVersion == null ? "" : latestVersion;
/* 14 */            this.notice = notice == null ? "" : notice;
                    this.downloadUrl = downloadUrl == null ? "" : downloadUrl;
                    this.githubUrl = githubUrl == null ? "" : githubUrl;
                    this.mustVersions = mustVersions == null ? "" : mustVersions;
                }

                public boolean hasNotice() {
                    return !this.notice.isEmpty();
                }

                public boolean hasDownloadUrl() {
                    return !this.downloadUrl.isEmpty();
                }

                public boolean hasGithubUrl() {
                    return !this.githubUrl.isEmpty();
                }

                /* 2.2.3：must 里的版本号用逗号（中英文均可）隔开，命中即强制更新 */
                public boolean isMustUpdate(String currentVersion) {
                    if (currentVersion == null || currentVersion.trim().isEmpty()
                            || this.mustVersions.isEmpty()) {
                        return false;
                    }
                    String[] parts = this.mustVersions.split("[,，;；\\s]+");
                    for (String part : parts) {
                        if (sameVersion(currentVersion, part)) {
                            return true;
                        }
                    }
                    return false;
                }

                /* 远端配置是手改的 JSON，经常出现缺右引号、值里裸换行、字段名拼错，
                   这里先按规范 JSON 取值，取不到再退回逐字段宽松解析 */
/* 18 */        public static UpdateConfig parse(String raw) {
                    String text = raw == null ? "" : raw;
                    String latest = lookup(text, "latestVer", "latestVersion", "version", "ver");
                    String notice = lookup(text, "notice", "txet", "text", "content", "description", "desc");
                    String download = lookup(text, "downloadUrl", "download_url", "download", "url", "link");
                    String github = lookup(text, "github", "githubUrl", "github_url", "githubLink");
                    String must = lookup(text, "must", "mustUpdate", "mustVersion", "forceUpdate");
                    return new UpdateConfig(latest.trim(), notice.trim(), normalizeUrl(download),
                            normalizeUrl(github), must.trim());
                }

                private static String lookup(String text, String... keys) {
                    for (String key : keys) {
                        String value = quotedValue(text, key);
                        if (!value.isEmpty()) {
                            return value;
                        }
                    }
                    for (String key : keys) {
                        String value = looseValue(text, key);
                        if (!value.isEmpty()) {
                            return value;
                        }
                    }
                    /* 2.2.3：兼容无引号 key，例如 github:"..." / must:"2.1.9,2.2.0" */
                    for (String key : keys) {
                        String value = bareValue(text, key);
                        if (!value.isEmpty()) {
                            return value;
                        }
                    }
                    return "";
                }

                /* 只有闭合引号后紧跟 , 或 } 才算合法字符串，避免把下一行的键名吃进来 */
                private static String quotedValue(String text, String key) {
                    Matcher matcher = Pattern.compile(
                            "\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"(?=\\s*[,}])")
                            .matcher(text);
                    if (matcher.find()) {
                        return unescape(matcher.group(1));
                    }
                    return "";
                }

                private static String looseValue(String text, String key) {
                    Matcher matcher = Pattern.compile(
                            "\"" + Pattern.quote(key) + "\"\\s*:\\s*\"?([^\"\\r\\n]*)")
                            .matcher(text);
                    if (!matcher.find()) {
                        return "";
                    }
                    String value = matcher.group(1).trim();
                    while (value.endsWith(",") || value.endsWith("，")) {
                        value = value.substring(0, value.length() - 1).trim();
                    }
                    return value;
                }

                /* 无引号 key：key\s*:\s*"value"，key 前必须是行首/逗号/左括号，避免误吃别的字段 */
                private static String bareValue(String text, String key) {
                    Matcher matcher = Pattern.compile(
                            "(?m)(?:^|[,{\\s])" + Pattern.quote(key) + "\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
                            .matcher(text);
                    if (matcher.find()) {
                        return unescape(matcher.group(1));
                    }
                    return "";
                }

                private static boolean sameVersion(String a, String b) {
                    String va = a == null ? "" : a.trim();
                    String vb = b == null ? "" : b.trim();
                    if (va.isEmpty() || vb.isEmpty()) {
                        return false;
                    }
                    String[] pa = va.split("[^0-9]+");
                    String[] pb = vb.split("[^0-9]+");
                    int len = Math.max(pa.length, pb.length);
                    for (int i = 0; i < len; i++) {
                        int ia = part(pa, i);
                        int ib = part(pb, i);
                        if (ia != ib) {
                            return false;
                        }
                    }
                    return true;
                }

                private static int part(String[] parts, int i) {
                    if (i >= parts.length || parts[i].isEmpty()) {
                        return 0;
                    }
                    try {
                        return Integer.parseInt(parts[i]);
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                }

                private static String unescape(String value) {
                    return value.replace("\\n", "\n")
                            .replace("\\r", "")
                            .replace("\\\"", "\"");
                }

                private static String normalizeUrl(String url) {
                    String value = url == null ? "" : url.trim();
                    if (value.isEmpty()) {
                        return "";
                    }
                    String lower = value.toLowerCase(java.util.Locale.ROOT);
                    if (lower.startsWith("http://") || lower.startsWith("https://")) {
                        return value;
                    }
                    return "https://" + value;
                }
            }
