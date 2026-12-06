Add-Type -AssemblyName System.Drawing
$bmp = New-Object Drawing.Bitmap 2200, 2600
$g = [Drawing.Graphics]::FromImage($bmp)
$g.Clear([Drawing.Color]::White)
$g.SmoothingMode = 'AntiAlias'
$font = New-Object Drawing.Font('Arial', 18)
$head = New-Object Drawing.Font('Arial', 30, [Drawing.FontStyle]::Bold)
$pen = New-Object Drawing.Pen([Drawing.Color]::DarkBlue, 3)
$brush = New-Object Drawing.SolidBrush([Drawing.Color]::AliceBlue)
$green = New-Object Drawing.SolidBrush([Drawing.Color]::Honeydew)
$yellow = New-Object Drawing.SolidBrush([Drawing.Color]::LemonChiffon)
$text = New-Object Drawing.SolidBrush([Drawing.Color]::Black)
function N($x,$y,$w,$h,$s,$b=$brush) { $r=New-Object Drawing.RectangleF($x, $y, $w, $h); $g.FillRectangle($b,$r); $g.DrawRectangle($pen,$x,$y,$w,$h); $f=New-Object Drawing.StringFormat; $f.Alignment='Center'; $f.LineAlignment='Center'; $g.DrawString($s,$font,$text,$r,$f) }
function A($x1,$y1,$x2,$y2) { $g.DrawLine($pen,$x1,$y1,$x2,$y2) }
function SH($y,$s) { $g.DrawString($s,$head,$text,60,$y) }
$g.DrawString('Pananakop - Complete Program Flowchart',$head,$text,60,25)
SH 90 'Startup and state selection'
N 80 140 360 70 'MainClass.main' $green
N 620 140 420 70 'Create Game and GameWindow'
N 1300 140 700 70 'Initialize game states and managers'
A 440 175 620 175; A 1040 175 1300 175
N 300 270 400 70 'Start game loop' $green; N 900 270 400 70 'Update'; N 1500 270 400 70 'Render'
A 1650 210 500 270; A 700 305 900 305; A 1300 305 1500 305
SH 410 'Menu and setup'
N 100 460 300 70 'MENU' $yellow; N 520 460 300 70 'Play'; N 940 460 300 70 'Continue'; N 1360 460 300 70 'Options'
A 400 495 520 495; A 400 495 940 495; A 400 495 1360 495
N 520 570 300 70 'Character select'; N 940 570 300 70 'Level select'; N 1360 570 300 70 'Options screen'
A 670 530 670 570; A 1090 530 1090 570; A 1510 530 1510 570
N 250 680 520 70 'Choose character and start level' $green; N 950 680 520 70 'Choose unlocked level' $green
A 670 640 510 680; A 1090 640 1210 680
SH 820 'Playing update loop'
N 80 870 420 70 'Playing.update(dt)' $green; N 600 870 450 70 'Cutscene active?' $yellow; N 1150 870 450 70 'Paused or overlay?' $yellow; N 1700 870 420 70 'Normal gameplay' $green
A 770 750 290 870; A 500 905 600 905; A 1050 905 1150 905; A 1600 905 1700 905
N 100 1000 380 70 'Update cutscene'; N 620 1000 380 70 'Update overlay'; N 1140 1000 380 70 'Update background'; N 1660 1000 380 70 'Update level and camera'
A 825 940 290 1000; A 825 940 810 1000; A 1375 940 1330 1000; A 1920 940 1850 1000
N 100 1130 380 70 'Update player'; N 620 1130 380 70 'Update objects and traps'; N 1140 1130 380 70 'Update enemies'; N 1660 1130 380 70 'Effects, boss UI and music'
A 290 1070 290 1130; A 810 1070 810 1130; A 1330 1070 1330 1130; A 1850 1070 1850 1130
SH 1270 'Gameplay rendering order'
N 80 1320 320 70 'Parallax background'; N 440 1320 320 70 'Level tiles'; N 800 1320 320 70 'Ground life'; N 1160 1320 320 70 'Player'; N 1520 1320 320 70 'Enemies'; N 1880 1320 240 70 'Objects'
A 1850 1200 240 1320; A 400 1355 440 1355; A 760 1355 800 1355; A 1120 1355 1160 1355; A 1480 1355 1520 1355; A 1840 1355 1880 1355
N 500 1440 520 70 'Player UI and boss UI'; N 1200 1440 620 70 'Pause, game-over or completion overlay'
A 2000 1390 760 1440; A 1020 1475 1200 1475
SH 1570 'Input routing'
N 100 1620 420 70 'Keyboard and mouse input' $green; N 700 1620 420 70 'Route by Gamestate' $yellow; N 1300 1620 360 70 'Menu actions'; N 1740 1620 420 70 'Playing actions'
A 520 1655 700 1655; A 1120 1655 1300 1655; A 1120 1655 1740 1655
N 1740 1730 420 70 'Move, jump, attack, block, dash, ultimate, pause'; A 1950 1690 1950 1730
SH 1840 'Level completion and ProgressMapUI'
N 100 1890 400 70 'Level completed' $green; N 650 1890 440 70 'Completion overlay'; N 1240 1890 500 70 'ProgressMapUI full map'; N 1890 1890 260 70 'Fog reveal'
A 1800 1475 300 1890; A 500 1925 650 1925; A 1090 1925 1240 1925; A 1740 1925 1890 1925
N 300 2020 500 70 'Animate route flow'; N 900 2020 420 70 'Continue selected?'; N 1500 2020 600 70 'Unlock and load next level' $green
A 2020 1960 550 2020; A 800 2055 900 2055; A 1320 2055 1500 2055
N 750 2150 520 70 'Reset gameplay and return to Playing'; A 1800 2090 1010 2150
SH 2280 'Mini-map during gameplay'
N 180 2340 500 70 'ProgressMapUI.drawMiniMap'; N 850 2340 500 70 'Show completed stages'; N 1520 2340 560 70 'Load map, fog and route assets'
A 950 1200 430 2340; A 680 2375 850 2375; A 1350 2375 1520 2375
$out = Join-Path (Get-Location) 'Pananakop_Program_Flowchart.png'
$bmp.Save($out,[Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose()
Write-Output $out
