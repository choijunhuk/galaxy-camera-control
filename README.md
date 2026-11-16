# 갤럭시 촬영음

**휴대폰에 설치한 앱에서 삼성 기본 카메라의 촬영음 설정을 끄고 켭니다. Shizuku나 루팅은 필요하지 않습니다.**

실험판입니다. 실제 S23 Ultra의 촬영음과 One UI 호환은 아직 검증하지 않았습니다. 앱은 삼성 비공개 설정값을 변경하므로 펌웨어에 따라 효과가 없거나 재부팅·업데이트 후 초기화될 수 있습니다.

## 다운로드

- **[휴대폰 앱 APK](https://github.com/choijunhuk/galaxy-camera-control/releases/download/v0.2.0-alpha.1/Galaxy-Camera.apk)**
- **[Android 14 이상 첫 설치용 Mac ZIP](https://github.com/choijunhuk/galaxy-camera-control/releases/download/v0.2.0-alpha.1/Galaxy-Camera-First-Install-Mac.zip)** — APK 포함
- [릴리스 페이지](https://github.com/choijunhuk/galaxy-camera-control/releases/tag/v0.2.0-alpha.1)

비공개 저장소이므로 권한이 있는 GitHub 계정으로 로그인해야 합니다.

## 첫 설치

이 앱은 삼성 비공개 설정을 직접 바꾸기 위해 **대상 SDK 22 호환 방식**을 사용합니다. Android 14/15는 이런 APK의 일반 탭 설치를 차단하므로, **처음 한 번 PC에서 설치해야 합니다.** Android 16과 최신 One UI의 실제 설치/동작은 미검증입니다. 일반 설치 앱처럼 바로 설치된다고 보장하지 않습니다.

1. 첫 설치용 Mac ZIP을 받아 압축을 풉니다.
2. 휴대폰의 **설정 → 휴대전화 정보 → 소프트웨어 정보 → 빌드번호**를 7번 누르고, **개발자 옵션 → USB 디버깅**을 켭니다. Mac에 USB로 연결합니다.
3. **Install Galaxy Camera.command**를 더블클릭합니다. 휴대폰에서 본인 Mac의 디버깅을 허용합니다. 미인증 안내로 끝나면 허용 후 다시 실행하세요. ADB가 없으면 Google 공식 도구를 자동으로 받습니다. 관리자 비밀번호는 필요하지 않습니다.
4. 설치된 **갤럭시 촬영음** 앱을 엽니다. 첫 실행에 구형 앱 권한 검토가 나오면 확인 후 **계속**을 누릅니다. 이 앱은 알림 기능을 사용하지 않으므로 알림은 꺼도 됩니다. 앱에서 **시스템 설정 권한 허용**을 누릅니다.

설치 이후에는 USB를 분리하고 **휴대폰 앱 안에서 끄기·켜기**를 사용합니다. 사용 후 USB 디버깅을 꺼도 앱에는 Shizuku나 실행 중인 ADB 서비스가 필요하지 않습니다. Android 13 이하에서는 APK 일반 설치 경로도 사용할 수 있으나 이 기기/버전 조합은 미검증입니다.

Mac이 다운로드한 스크립트를 차단하면 시스템의 파일 열기 안내를 확인하거나, 내용을 확인한 뒤 터미널에 `bash `를 입력하고 **Install Galaxy Camera.command**를 끌어놓아 실행할 수 있습니다. 휴대폰의 회사/학교 관리 정책이나 보안 설정이 USB·APK 설치를 제한할 수 있습니다. 도구는 이 정책을 자동으로 해제하지 않습니다.

Windows/Linux 또는 직접 설치할 때:

```bash
adb install -r --bypass-low-target-sdk-block Galaxy-Camera.apk
```

`--bypass-low-target-sdk-block`는 Android가 문서화한 ADB 설치 옵션입니다. 앱의 대상 SDK 제한을 우회해 해당 APK 하나를 설치하며, 시스템의 전역 보안 설정을 바꾸지 않습니다.

## 휴대폰에서 사용

- **촬영음 끄기:** 설정값 0을 적용하고 다시 읽어 확인합니다. 휴대폰을 **진동 또는 무음 모드**로 바꾸고 **삼성 기본 카메라를 다시 열어 촬영음**을 확인하세요.
- **촬영음 켜기:** 설정값 1을 적용하고 다시 읽어 확인합니다.
- **처음 설정으로 복원:** 앱이 첫 변경 전에 저장한 값으로 복원합니다. 원래 키가 없었다면 키를 삭제합니다.
- **삼성 카메라 열기:** 기본 카메라로 이동해 직접 확인합니다.

**설정값 확인은 실제 촬영음 검증이 아닙니다.** 앱 삭제나 데이터 초기화 전 먼저 복원하세요. 앱 데이터가 사라지면 최초 값 백업도 사라집니다. 기존 Mac 도구로 만든 백업과 휴대폰 앱의 백업은 각각 별도로 관리됩니다.

## 변경·권한 범위

앱은 현재 Android 사용자의 `Settings.System` 중 `csc_pref_camera_forced_shuttersound_key`만 읽고 변경합니다. 요청 권한은 `WRITE_SETTINGS` 하나이며 인터넷·카메라·마이크·저장소 권한은 요청하지 않습니다. 시스템 설정 변경 권한 자체는 이 키 하나로 제한되는 권한이 아니므로, 권한을 부여하기 전에 소스와 서명을 확인할 수 있습니다. 전체 음량이나 벨소리 모드는 자동으로 바꾸지 않습니다.

첫 변경 전 앱 전용 저장소에 원래 값을 동기 저장합니다. 반복 적용해도 최초 백업을 유지합니다. 저장/변경/복원 검증에 실패하면 성공으로 표시하지 않습니다. 삼성 이외 기기에서는 변경 버튼이 비활성화됩니다.

## 개발·검증

런타임 외부 라이브러리는 없습니다. Android SDK와 Java 17을 사용합니다. 구형 대상 SDK는 호환 구현을 위한 의도적인 선택으로, Play Store 배포용 구성이 아닙니다. 대상 SDK를 올리면 비공개 설정 쓰기가 차단될 수 있습니다.

```bash
bash tools/test-android-core.sh
cd android
./gradlew :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
```

릴리스 APK는 로컬의 영구 서명 키로 서명합니다. 로컬 Gradle의 소켓 생성이 제한되면 `python3 tools/build-apk.py`로 같은 Java/XML 소스를 설치된 Android SDK 도구로 빌드할 수 있습니다. 키와 비밀번호는 `android/.signing/`에만 두며 Git에 넣지 않습니다. APK 검증에는 `apksigner verify`와 `zipalign -c`를 사용합니다.

검증 항목별 결과는 [docs/verification.md](docs/verification.md)에 기록합니다. CI의 AOSP 에뮬레이터 검증은 삼성 기본 카메라 동작 검증을 대체하지 않습니다.

## 근거

- [camsung upstream: 대상 SDK 22와 직접 설정 변경, 첫 ADB 설치](https://github.com/ericswpark/camsung)
- [Android 14: 낮은 대상 SDK 설치 제한과 ADB 옵션](https://developer.android.com/about/versions/14/behavior-changes-all)
- [Android 15: 설치 제한](https://developer.android.com/about/versions/15/behavior-changes-all)
- [Android Settings.System](https://developer.android.com/reference/android/provider/Settings.System)
- [Samsung: 모델·통신사에 따른 촬영음 설정 차이](https://www.samsung.com/us/support/troubleshoot/TSG10001530/)

기존 PC 직접 제어 도구는 `Galaxy Camera.command`와 v0.1.0-alpha.1 릴리스에 남아 있습니다. 새 앱은 그 도구를 실행하지 않습니다.
