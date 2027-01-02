; Bộ cài NekoRecord cho Windows (Inno Setup 6). CI build bằng:
;   ISCC /DAppVersion=... /DSrcExe=<đường dẫn exe> /DOutName=<tên file bộ cài> NekoRecord.iss
#ifndef AppVersion
  #define AppVersion "0.0.0"
#endif
#ifndef SrcExe
  #define SrcExe "..\dist\NekoRecord.exe"
#endif
#ifndef OutName
  #define OutName "NekoRecord-Setup"
#endif
#define AppExe "NekoRecord.exe"

[Setup]
AppId={{5B1F3C7A-8E24-4C61-9A0D-3E7A58C9B2D1}
AppName=NekoRecord
AppVersion={#AppVersion}
AppVerName=NekoRecord {#AppVersion}
AppPublisher=Neko Archive
AppPublisherURL=https://github.com/swtneko/NekoRecord
AppSupportURL=https://github.com/swtneko/NekoRecord/issues
; Cài cho riêng người dùng hiện tại (không cần quyền Admin). Mặc định: %LocalAppData%\Programs\NekoRecord.
; App lưu cấu hình / token / video ngay cạnh file exe, nên thư mục cài phải là chỗ ghi được (tránh C:\Program Files).
PrivilegesRequired=lowest
DefaultDirName={autopf}\NekoRecord
DefaultGroupName=NekoRecord
DisableProgramGroupPage=yes
DisableDirPage=no
UsePreviousAppDir=yes
OutputDir=out
OutputBaseFilename={#OutName}
SetupIconFile=..\icon.ico
UninstallDisplayIcon={app}\{#AppExe}
UninstallDisplayName=NekoRecord
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
CloseApplications=yes
RestartApplications=no
VersionInfoVersion=1.0.0.0
ShowLanguageDialog=no

[Languages]
Name: "vi"; MessagesFile: "Vietnamese.isl"

[CustomMessages]
vi.TaskDesktop=Tạo biểu tượng NekoRecord ngoài màn hình nền (Desktop)
vi.TaskStartup=Tự khởi động NekoRecord cùng Windows
vi.TaskGroup=Tuỳ chọn thêm:
vi.RunNow=Chạy NekoRecord ngay bây giờ
vi.DataNote=Cấu hình, token và video quay được lưu ngay trong thư mục cài đặt. Gỡ cài đặt sẽ KHÔNG xoá các dữ liệu này.

[Tasks]
Name: "desktopicon"; Description: "{cm:TaskDesktop}"; GroupDescription: "{cm:TaskGroup}"
Name: "startup"; Description: "{cm:TaskStartup}"; GroupDescription: "{cm:TaskGroup}"; Flags: unchecked

[Files]
Source: "{#SrcExe}"; DestDir: "{app}"; DestName: "{#AppExe}"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\NekoRecord"; Filename: "{app}\{#AppExe}"
Name: "{autodesktop}\NekoRecord"; Filename: "{app}\{#AppExe}"; Tasks: desktopicon
Name: "{userstartup}\NekoRecord"; Filename: "{app}\{#AppExe}"; Tasks: startup

[Run]
Filename: "{app}\{#AppExe}"; Description: "{cm:RunNow}"; WorkingDir: "{app}"; Flags: nowait postinstall skipifsilent

[Code]
var
  NoteAdded: Boolean;

procedure CurPageChanged(CurPageID: Integer);
begin
  if (CurPageID = wpSelectDir) and (not NoteAdded) then
  begin
    NoteAdded := True;
    WizardForm.SelectDirLabel.Caption := WizardForm.SelectDirLabel.Caption + #13#10#13#10 + CustomMessage('DataNote');
  end;
end;
