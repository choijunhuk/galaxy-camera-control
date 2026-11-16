# Galaxy Camera Control

Galaxy S23 Ultra의 **삼성 기본 카메라 촬영음 설정**을 Mac에서 적용하고 복원하는 도구입니다.

**현재 상태: 실험 버전. 실제 S23 Ultra 촬영음 검증은 아직 하지 않았습니다.** 삼성의 비공개 설정을 사용하므로 One UI/지역/통신사/보안 업데이트에 따라 효과가 없거나 초기화될 수 있습니다. 별도 카메라 앱이나 루팅은 사용하지 않습니다.

## 다운로드와 사용

**[Mac용 ZIP 다운로드](https://github.com/choijunhuk/galaxy-camera-control/releases/download/v0.1.0-alpha.1/Galaxy-Camera-Mac.zip)** · [릴리스 페이지](https://github.com/choijunhuk/galaxy-camera-control/releases/tag/v0.1.0-alpha.1)

비공개 저장소이므로 저장소 접근 권한이 있는 GitHub 계정으로 로그인해야 합니다.

1. ZIP을 받아 압축을 풉니다.
2. S23 Ultra에서 **설정 → 휴대전화 정보 → 소프트웨어 정보 → 빌드번호**를 7번 눌러 개발자 옵션을 켭니다. **개발자 옵션 → USB 디버깅**을 켜고 USB로 연결합니다.
3. `Galaxy Camera.command`를 더블클릭하고 휴대폰의 디버깅 허용 창에서 본인 Mac을 허용합니다. 미인증 안내로 종료되면 허용 후 파일을 다시 엽니다. 메뉴에서 **1) 무음 설정 적용**을 선택합니다. 처음 실행 시 ADB가 없으면 Google 공식 Android Platform Tools를 자동으로 내려받습니다. 관리자 비밀번호는 필요하지 않습니다.
4. **휴대폰을 진동 또는 무음 모드로 바꾸고 기본 카메라를 다시 열어 사진을 찍어 소리를 확인합니다.** `설정값 0 확인`은 실제 무음 성공을 뜻하지 않습니다.
5. 되돌리려면 같은 Mac에서 다시 실행하고 **2) 원래 설정 복원**을 선택합니다.

USB 사용이 차단되면 휴대폰의 보안/관리 정책 안내를 확인하세요. 회사나 학교가 관리하는 기기는 정책상 사용할 수 없을 수 있습니다. 사용 후 USB 디버깅은 꺼도 됩니다. 재부팅/업데이트 후 촬영음이 돌아오면 도구로 상태를 다시 확인하세요.

### 실행 문제가 생기면

연결 전 실행해서 종료되었다면 휴대폰을 연결한 뒤 다시 열면 됩니다. macOS가 다운로드한 스크립트 실행을 차단하면 시스템이 제공하는 파일 열기 안내를 따르거나, 파일 내용을 확인한 뒤 터미널에서 직접 실행할 수 있습니다.

```bash
bash "$HOME/Downloads/Galaxy-Camera-Mac/Galaxy Camera.command"
```

압축을 푼 폴더 위치에 맞게 경로를 바꿔주세요. 터미널에 `bash `를 입력한 뒤 파일을 끌어놓아도 됩니다. 여러 기기가 연결된 경우에는 하나만 연결하거나 아래의 `--serial`을 사용하세요.

## 변경 범위

- 현재 Android 사용자의 `Settings.System` 중 `csc_pref_camera_forced_shuttersound_key` **한 항목만** 변경합니다. 전체 시스템 음량이나 벨소리 모드를 자동으로 바꾸지 않습니다.
- 첫 변경 전 원래 값을 Mac의 `~/Library/Application Support/GalaxyCameraControl/backups/`에 저장합니다. 반복 적용해도 최초 백업을 유지합니다. 원래 키가 없었으면 복원 때 해당 키를 삭제합니다.
- 백업은 기기와 Android 사용자별로 분리합니다. 복원 확인에 실패하면 백업을 남깁니다. 백업 폴더를 삭제하거나 다른 Mac에서 실행하면 원래 값 자동 복원이 불가능합니다.
- 읽기 결과와 실제 촬영음은 별도입니다. 명령 거부, 예상하지 못한 응답, 다른 제조사, 여러 기기, 미인증 기기에서는 변경을 중단합니다.
- 로그나 사진을 전송하지 않습니다. 최초 ADB 다운로드만 Google 서버에 접속합니다. ADB 자체가 로컬 디버깅 서버를 실행하며, 상태 확인만으로도 연결 과정에서 서버가 시작될 수 있습니다.

## 왜 APK 대신 Mac 도구인가

일반적인 최신 APK에 `WRITE_SETTINGS` 권한을 주는 것만으로는 비공개 시스템 설정을 변경할 수 없습니다. AOSP SettingsProvider는 shell UID에 별도 예외를 적용합니다. 구형 target SDK APK의 설치 제한을 우회하는 방식 대신 ADB shell로 필요한 설정만 변경합니다.

- [Android Settings.System](https://developer.android.com/reference/android/provider/Settings.System)
- [AOSP SettingsProvider 구현](https://android.googlesource.com/platform/frameworks/base/+/14c80cf363c6f657783969e64eef9c3a3619d753/packages/SettingsProvider/src/com/android/providers/settings/SettingsProvider.java)
- [Samsung 촬영음 안내: 모델과 통신사에 따른 차이](https://www.samsung.com/us/support/troubleshoot/TSG10001530/)
- [camsung upstream: 같은 설정 키와 진동/무음 모드 요구사항](https://github.com/ericswpark/camsung)
- [Google Android Platform Tools](https://developer.android.com/tools/releases/platform-tools)

삼성 비공개 키의 모든 One UI 버전에 대한 공식 호환 보장은 없습니다. 위 근거는 구현 선택의 근거이며, S23 Ultra 실기기 통과를 의미하지 않습니다.

## 개발 및 검증

런타임 앱 라이브러리는 없습니다. Mac 기본 Bash, curl, unzip과 Android Platform Tools를 사용합니다. 자동 테스트만 Python 3 표준 라이브러리를 사용합니다. Linux에서는 ADB를 직접 설치한 뒤 터미널로 사용할 수 있습니다. Windows 실행기는 포함하지 않습니다.

```bash
bash -n 'Galaxy Camera.command'
bash -n tools/package.sh
python3 -m unittest discover -s tests -v
bash tools/package.sh
```

```bash
bash 'Galaxy Camera.command' status
bash 'Galaxy Camera.command' mute
bash 'Galaxy Camera.command' restore
bash 'Galaxy Camera.command' --serial SERIAL status
```

테스트는 가짜 ADB로 실제 진입 스크립트를 실행합니다. `ADB=/absolute/path/to/adb`와 `GALAXY_CAMERA_STATE_DIR=/path`는 테스트 또는 경로 변경용 환경변수입니다. CI는 구문 검사, ShellCheck, 격리 테스트와 ZIP 생성을 수행합니다. 실기기 체크는 [검증 기록](docs/verification.md)을 참고하세요.
