package moe.rukamori.archivetune.modules

import org.json.JSONArray
import org.json.JSONObject

object BitchordManifestReader {

    fun isManifest(json: JSONObject): Boolean {
        val resources = json.optJSONArray("resources") ?: return false
        val hasResources = (0 until resources.length()).any {
            resources.optString(it) in setOf("search", "stream", "metadata")
        }
        return json.optString("id").isNotBlank() &&
            json.optString("name").isNotBlank() &&
            hasResources
    }

    fun read(json: JSONObject, manifestUrl: String): String {
        val rawId = json.getString("id").lowercase()
            .replace(Regex("[^a-z0-9._-]"), ".")
            .trim('.')
            .ifBlank { "bitchord.addon" }
        val id = if (rawId.first().isLetterOrDigit()) rawId else "addon.$rawId"
        val name = json.getString("name")
        val version = json.optString("version", "1.0.0").ifBlank { "1.0.0" }
        val baseUrl = manifestUrl.substringBeforeLast("/manifest.json").trimEnd('/')

        val settingsObj = JSONObject()
        when (val rawSettings = json.opt("settings")) {
            is JSONObject -> rawSettings.keys().forEach { settingsObj.put(it, rawSettings.get(it)) }
            is JSONArray -> {
                for (i in 0 until rawSettings.length()) {
                    val item = rawSettings.optJSONObject(i) ?: continue
                    val key = item.optString("key").ifBlank { continue }
                    val copy = JSONObject(item.toString())
                    if (!copy.has("defaultValue") && copy.has("default")) {
                        copy.put("defaultValue", copy.get("default"))
                    }
                    settingsObj.put(key, copy)
                }
            }
        }

        val metadata = JSONObject()
            .put("id", id)
            .put("name", name)
            .put("version", version)
            .put("author", "BitChord Addon")
            .put("description", json.optString("description", "BitChord / Stremio audio addon"))
            .put("capabilities", JSONArray(listOf("searchTracks", "getTrackStreamUrl")))
            .put("settings", settingsObj)

        val script = """
            const BASE_URL = ${JSONObject.quote(baseUrl)};

            function parseDuration(raw) {
                if (typeof raw === 'number') return raw > 10000 ? Math.floor(raw / 1000) : raw;
                if (typeof raw === 'string' && raw.includes(':')) {
                    const parts = raw.split(':').map(Number);
                    if (parts.length === 2) return parts[0] * 60 + parts[1];
                    if (parts.length === 3) return parts[0] * 3600 + parts[1] * 60 + parts[2];
                }
                return 0;
            }

            function readSetting(context, key) {
                if (!context || !context.settings || !context.settings[key]) return undefined;
                const entry = context.settings[key];
                return (entry && typeof entry === 'object' && 'value' in entry) ? entry.value : entry;
            }

            async function requestJson(url) {
                const res = await fetch(url, { headers: { 'Accept': 'application/json' } });
                if (!res || !res.ok) throw new Error('HTTP_' + (res ? res.status : 'ERROR'));
                return await res.json();
            }

            function scoreStream(s) {
                const label = ((s.name || '') + ' ' + (s.title || '') + ' ' + (s.description || '') + ' ' + (s.quality || '') + ' ' + (s.audioQuality || '') + ' ' + (s.codec || '') + ' ' + (s.url || '')).toLowerCase();
                let score = 0;
                if (label.includes('24-bit') || label.includes('24bit') || label.includes('hi-res') || label.includes('hires') || label.includes('max')) score += 1000;
                if (label.includes('flac') || label.includes('lossless') || label.includes('alac') || label.includes('wav')) score += 500;
                if (label.includes('320')) score += 200;
                if (typeof s.bitrate === 'number') score += Math.floor(s.bitrate / 1000);
                return score;
            }

            function detectContainer(best, isFlac) {
                const streamUrl = String(best.url || '');
                const lowerUrl = streamUrl.toLowerCase();
                const rawMime = String(best.mimeType || best.mime || '').toLowerCase();

                if (rawMime.includes('dash') || lowerUrl.startsWith('data:application/dash+xml') || lowerUrl.includes('.mpd')) {
                    return { mimeType: 'application/dash+xml', streamType: 'dash' };
                }
                if (rawMime.includes('mpegurl') || lowerUrl.includes('.m3u8')) {
                    return { mimeType: 'application/x-mpegURL', streamType: 'hls' };
                }
                if (rawMime) {
                    return { mimeType: best.mimeType || best.mime, streamType: undefined };
                }
                if (lowerUrl.includes('.flac')) {
                    return { mimeType: 'audio/flac', streamType: undefined };
                }
                if (lowerUrl.includes('.mp4') || lowerUrl.includes('.m4a') || lowerUrl.includes('tidal.com') || isFlac) {
                    return { mimeType: 'audio/mp4', streamType: undefined };
                }
                return { mimeType: undefined, streamType: undefined };
            }

            async function searchTracks(query, limit, context) {
                const q = encodeURIComponent(String(query || '').trim());
                if (!q) return [];
                const maxItems = (typeof limit === 'number' && limit > 0) ? limit : 10;
                const data = await requestJson(BASE_URL + '/search?q=' + q);
                const items = data.tracks || data.metas || data.results || (Array.isArray(data) ? data : []);
                return items.slice(0, maxItems).map(item => {
                    const artistsList = Array.isArray(item.artists)
                        ? item.artists.map(a => String(typeof a === 'string' ? a : (a && a.name ? a.name : ''))).filter(Boolean)
                        : [String(item.artist || item.subtitle || (context && context.song && context.song.artist) || 'Unknown Artist')];
                    const trackId = String(item.id || item.trackId || '');
                    const durationSec = parseDuration(item.duration || item.length);
                    const result = {
                        id: trackId,
                        title: String(item.title || item.name || 'Unknown Title'),
                        artists: artistsList
                    };
                    if (item.album) {
                        result.album = String(typeof item.album === 'string' ? item.album : (item.album.title || item.album.name || ''));
                    }
                    if (durationSec > 0) result.duration = durationSec;
                    if (item.isrc) result.isrc = String(item.isrc);
                    return result;
                }).filter(t => t.id);
            }

            async function getTrackStreamUrl(trackId, quality, context) {
                const cleanId = String(typeof trackId === 'string' ? trackId : (trackId && trackId.id ? trackId.id : ''));
                const encodedId = encodeURIComponent(cleanId);
                const selectedQuality = quality || readSetting(context, 'quality') || readSetting(context, 'audioQuality') || readSetting(context, 'format') || 'HI_RES_LOSSLESS';
                const qParam = encodeURIComponent(String(selectedQuality));

                const endpoints = [
                    BASE_URL + '/stream?id=' + encodedId + '&quality=' + qParam,
                    BASE_URL + '/stream/' + encodedId + '?quality=' + qParam,
                    BASE_URL + '/stream?id=' + encodedId,
                    BASE_URL + '/stream/' + encodedId
                ];

                let lastError = 'HTTP_404';
                for (const url of endpoints) {
                    try {
                        const data = await requestJson(url);
                        const streams = (data.streams || (data.url ? [data] : (data.streamUrl ? [{ url: data.streamUrl }] : (Array.isArray(data) ? data : []))))
                            .filter(s => s && (s.url || s.streamUrl))
                            .map(s => Object.assign({}, s, { url: s.url || s.streamUrl }))
                            .sort((a, b) => scoreStream(b) - scoreStream(a));
                        const best = streams[0];
                        if (best) {
                            const label = ((best.name || '') + ' ' + (best.title || '') + ' ' + (best.quality || '') + ' ' + (best.audioQuality || '') + ' ' + (best.codec || '') + ' ' + (best.url || '')).toLowerCase();
                            const isHiRes = label.includes('24-bit') || label.includes('24bit') || label.includes('hi-res') || label.includes('hires');
                            const isFlac = isHiRes || label.includes('flac') || label.includes('lossless');
                            const container = detectContainer(best, isFlac);
                            const headers = best.behaviorHints && best.behaviorHints.proxyHeaders && best.behaviorHints.proxyHeaders.request
                                ? best.behaviorHints.proxyHeaders.request
                                : (best.headers || {});
                            const out = {
                                url: String(best.url),
                                headers: headers,
                                codecs: best.codecs || best.codec || (isFlac ? 'flac' : 'mp4a.40.2'),
                                bitrate: typeof best.bitrate === 'number' ? best.bitrate : (isHiRes ? 2304000 : (isFlac ? 1411000 : 320000)),
                                sampleRate: typeof best.sampleRate === 'number' ? best.sampleRate : (isHiRes ? 96000 : 44100),
                                variant: isHiRes ? 'hires' : (isFlac ? 'lossless' : 'standard')
                            };
                            if (container.mimeType) out.mimeType = container.mimeType;
                            if (container.streamType) out.streamType = container.streamType;
                            return out;
                        }
                    } catch (err) {
                        lastError = String(err && err.message ? err.message : err);
                    }
                }
                throw new Error(lastError + ' (' + cleanId + ')');
            }

            module.exports = { searchTracks, getTrackStreamUrl };
        """.trimIndent()

        return """
            return (function() {
                const module = {exports: {}};
                const exports = module.exports;
                (function() {
            $script
                })();
                const provider = module.exports;
                const metadata = JSON.parse(${JSONObject.quote(metadata.toString())});
                return Object.assign(provider, {
                    id: metadata.id,
                    name: metadata.name,
                    version: metadata.version,
                    author: metadata.author || '',
                    description: metadata.description || '',
                    labels: metadata.labels || [],
                    tags: metadata.tags || [],
                    settings: metadata.settings || {},
                    displayName: metadata.displayName || '',
                    homepage: metadata.homepage || '',
                    repository: metadata.repository || '',
                    license: metadata.license || '',
                    type: metadata.type || [],
                    minAppVersion: metadata.minAppVersion || '',
                    requiredRuntimeFeatures: metadata.requiredRuntimeFeatures || [],
                    iconBase64: metadata.iconBase64 || ''
                });
            })();
        """.trimIndent()
    }
}
