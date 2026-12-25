package com.andfast.browser.core.privacy

import java.security.SecureRandom

/**
 * Generates an idempotent JavaScript privacy shield injected before page scripts execute.
 * - Neutralizes WebRTC IP leaks
 * - Adds per-session subtle noise to Canvas & AudioContext
 * - Masks WebGL GPU vendor/renderer, hardwareConcurrency, deviceMemory, battery, timezone (UTC)
 * - Blocks navigator.sendBeacon tracking pings
 */
object FingerprintShield {

    // Generic frozen Chrome Mobile UA without device model fingerprint
    const val GENERIC_MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    const val GENERIC_DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    // Ephemeral session noise seed generated once per app launch in RAM
    private val sessionSeed: Int = SecureRandom().nextInt(1_000_000) + 17

    fun buildShieldScript(
        fingerprintProtection: Boolean,
        webrtcBlock: Boolean,
        blockBeacon: Boolean
    ): String {
        if (!fingerprintProtection && !webrtcBlock && !blockBeacon) return ""

        val webrtcPart = if (webrtcBlock) {
            """
            try {
                const blockedErr = () => new DOMException("WebRTC disabled by AndFast Shield", "NotAllowedError");
                const DummyPeerConnection = function() { throw blockedErr(); };
                DummyPeerConnection.generateCertificate = () => Promise.reject(blockedErr());
                Object.defineProperty(window, 'RTCPeerConnection', { value: DummyPeerConnection, configurable: false });
                Object.defineProperty(window, 'webkitRTCPeerConnection', { value: DummyPeerConnection, configurable: false });
                Object.defineProperty(window, 'mozRTCPeerConnection', { value: DummyPeerConnection, configurable: false });
                Object.defineProperty(window, 'RTCDataChannel', { value: undefined, configurable: false });
                Object.defineProperty(window, 'RTCSessionDescription', { value: undefined, configurable: false });
                Object.defineProperty(window, 'RTCIceCandidate', { value: undefined, configurable: false });
                if (navigator.mediaDevices) {
                    navigator.mediaDevices.enumerateDevices = () => Promise.resolve([]);
                    navigator.mediaDevices.getUserMedia = () => Promise.reject(blockedErr());
                    if (navigator.mediaDevices.getDisplayMedia) {
                        navigator.mediaDevices.getDisplayMedia = () => Promise.reject(blockedErr());
                    }
                }
            } catch (_) {}
            """.trimIndent()
        } else ""

        val beaconPart = if (blockBeacon) {
            """
            try {
                if (typeof navigator.sendBeacon === 'function') {
                    navigator.sendBeacon = function() { return false; };
                }
            } catch (_) {}
            """.trimIndent()
        } else ""

        val fpPart = if (fingerprintProtection) {
            """
            try {
                const defineRO = (obj, prop, val) => {
                    try {
                        Object.defineProperty(obj, prop, { get: () => val, configurable: true });
                    } catch (_) {}
                };

                defineRO(navigator, 'hardwareConcurrency', 4);
                defineRO(navigator, 'deviceMemory', 4);
                defineRO(navigator, 'language', 'en-US');
                defineRO(navigator, 'languages', Object.freeze(['en-US', 'en']));
                defineRO(navigator, 'doNotTrack', '1');
                defineRO(navigator, 'globalPrivacyControl', true);
                defineRO(navigator, 'webdriver', false);
                defineRO(navigator, 'maxTouchPoints', 5);
                if ('getBattery' in navigator) {
                    navigator.getBattery = () => Promise.reject(new Error('Disabled'));
                }
                if ('connection' in navigator) {
                    defineRO(navigator, 'connection', undefined);
                }

                // UTC timezone normalization
                Date.prototype.getTimezoneOffset = function() { return 0; };
                const origDateTimeFormat = Intl.DateTimeFormat;
                Intl.DateTimeFormat = function(locales, options) {
                    const opts = Object.assign({}, options || {}, { timeZone: 'UTC' });
                    return new origDateTimeFormat(locales || 'en-US', opts);
                };
                Intl.DateTimeFormat.prototype = origDateTimeFormat.prototype;
                Intl.DateTimeFormat.supportedLocalesOf = origDateTimeFormat.supportedLocalesOf;

                // Subtle session-seeded Canvas noise
                const seed = $sessionSeed;
                const applyCanvasNoise = (ctx, w, h) => {
                    try {
                        if (w <= 0 || h <= 0 || w * h > 400000) return;
                        const origGet = CanvasRenderingContext2D.prototype.getImageData;
                        const data = origGet.call(ctx, 0, 0, Math.min(w, 16), Math.min(h, 16));
                        if (data && data.data && data.data.length >= 4) {
                            data.data[0] = (data.data[0] ^ (seed & 3)) & 255;
                            data.data[1] = (data.data[1] ^ ((seed >> 2) & 3)) & 255;
                            ctx.putImageData(data, 0, 0);
                        }
                    } catch (_) {}
                };

                const origToDataURL = HTMLCanvasElement.prototype.toDataURL;
                HTMLCanvasElement.prototype.toDataURL = function() {
                    const ctx = this.getContext('2d');
                    if (ctx) applyCanvasNoise(ctx, this.width, this.height);
                    return origToDataURL.apply(this, arguments);
                };

                const origToBlob = HTMLCanvasElement.prototype.toBlob;
                HTMLCanvasElement.prototype.toBlob = function() {
                    const ctx = this.getContext('2d');
                    if (ctx) applyCanvasNoise(ctx, this.width, this.height);
                    return origToBlob.apply(this, arguments);
                };

                // WebGL Vendor & Renderer masking
                const spoofWebGL = (proto) => {
                    if (!proto || !proto.getParameter) return;
                    const origGetParam = proto.getParameter;
                    proto.getParameter = function(param) {
                        if (param === 37445) return 'Google Inc.';
                        if (param === 37446) return 'ANGLE (Generic GPU)';
                        return origGetParam.apply(this, arguments);
                    };
                };
                if (window.WebGLRenderingContext) spoofWebGL(WebGLRenderingContext.prototype);
                if (window.WebGL2RenderingContext) spoofWebGL(WebGL2RenderingContext.prototype);

                // Subtle AudioContext fingerprint noise
                if (window.AudioBuffer && AudioBuffer.prototype.getChannelData) {
                    const origGetChannelData = AudioBuffer.prototype.getChannelData;
                    AudioBuffer.prototype.getChannelData = function() {
                        const res = origGetChannelData.apply(this, arguments);
                        if (res && res.length > 0 && !res.__andfastNoised) {
                            res[0] = res[0] + ((seed % 7) * 1e-7);
                            res.__andfastNoised = true;
                        }
                        return res;
                    };
                }
            } catch (_) {}
            """.trimIndent()
        } else ""

        return """
            (function() {
                if (window.__andfastShieldV1) return;
                window.__andfastShieldV1 = true;
                $webrtcPart
                $beaconPart
                $fpPart
            })();
        """.trimIndent()
    }
}
