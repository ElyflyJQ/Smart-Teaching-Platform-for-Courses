$ErrorActionPreference='Stop'
function Invoke-PlatformTest($path,$body=$null,$method='POST',$expect=0){
  $params=@{Uri="http://127.0.0.1:18195/api/$path";Headers=$h;ContentType='application/json; charset=utf-8';SkipHttpErrorCheck=$true}
  if($method -eq "DELETE"){$params.Method="DELETE"}elseif($null -ne $body){$params.Method=$method;$params.Body=ConvertTo-Json $body -Depth 6}
  $res=Invoke-RestMethod @params
  if($res.code -ne $expect){throw "$path $($res.code) $($res.message)"}
  $res.data
}
$h=@{}
$n='d'+(Get-Random)
$t=@{username='t'+$n;password=[guid]::NewGuid().ToString('N').Substring(0,12);realName='整合演示教师'}
$uid=(Invoke-PlatformTest auth/register/teacher $t).id
$h=@{Authorization="Bearer $((Invoke-PlatformTest auth/login $t).token)"}
$teacher=$h
$c=(Invoke-PlatformTest classes @{grade='2026';major='软件工程';name="软件工程$n";headTeacherId=$uid}).basic.id
$null=Invoke-PlatformTest "classes/$c/students/import" @{students=@(@{studentNo=$n;realName='演示学生'},@{studentNo="s$n";realName='学生乙'})}
$name="C++程序设计 $n"
$course=(Invoke-PlatformTest courses @{name=$name;outline='基础';introHtml='<p>程序设计</p>';classIds=@($c)}).id
$other=(Invoke-PlatformTest courses @{name="其他课程$n"}).id
$null=Invoke-PlatformTest "courses/$course/status" @{status='ACTIVE'} PUT
$null=Invoke-PlatformTest "knowledge/chapters?courseId=$course" @{name='第一章 · 程序基础';description=''}
$ch=(Invoke-PlatformTest "knowledge?courseId=$course").id
foreach($title in '标准输入输出','整数运算'){$null=Invoke-PlatformTest "knowledge/chapters/$ch/points" @{name=$title;description='掌握输入输出及整数运算。'}}
$points=(Invoke-PlatformTest "knowledge?courseId=$course").points.id
if($points.Count -ne 2){throw 'points'}
$a=@{title='整数练习';requirement='试说明整数运算的范围';courseId=$course;classId=$c;knowledgeIds=@($points);startAt='2026-01-01T00:00:00';deadline='2029-01-01T00:00:00'}
$aid=(Invoke-PlatformTest assignments $a).assignment.id
$a.knowledgeIds=@($points[0])
$null=Invoke-PlatformTest "assignments/$aid" $a PUT
$type=(Invoke-PlatformTest questions/types @{courseId=$course;courseName=$name;name='判断题';answerMode='TRUE_FALSE'}).id
$bank=(Invoke-PlatformTest "questions/types/$type/banks" @{name='基础题库'}).id
$q=@{bankId=$bank;stem='1+1等于2';answer='T';difficulty='EASY';knowledgeIds=@($points)}
$qid=(Invoke-PlatformTest questions $q).id
$q.knowledgeIds=@($points[1])
$null=Invoke-PlatformTest "questions/$qid" $q PUT
if((Invoke-PlatformTest "questions/$qid").knowledgeIds[0] -ne $points[1]){throw 'question'}
$task=@{courseId=$other;title='两数求和';requirements='输入两个整数，输出和。样例 3 5，输出 8。';ids=@($points);cases=@(@{stdin='3 5';expected='8'},@{stdin='-1 2';expected='1'})}
$null=Invoke-PlatformTest experiments $task POST 40000
$task.courseId=$course
$temp=Invoke-PlatformTest experiments $task
$task.title='草稿修改'
$null=Invoke-PlatformTest "experiments/$temp" $task PUT
if((Invoke-PlatformTest "experiments?courseId=$course").title -ne $task.title){throw 'draft'}
$null=Invoke-PlatformTest "experiments/${temp}?courseId=$course" $null DELETE
$task.title='两数求和'
$id=Invoke-PlatformTest experiments $task
$count=Invoke-PlatformTest "practice/$id/classes/$c" @{}
if($count -ne 2 -or (Invoke-PlatformTest "practice/$id/classes/$c" @{}) -ne 0){throw "publish $count"}
$null=Invoke-PlatformTest "experiments/$id" $task PUT
$null=Invoke-PlatformTest "experiments/${id}?courseId=$course" $null DELETE 40900
$task.title='发布后不能修改'
$null=Invoke-PlatformTest "experiments/$id" $task PUT 40900
$h=@{}
$h=@{Authorization="Bearer $((Invoke-PlatformTest auth/login @{username=$n;password='123456'}).token)"}
$null=Invoke-PlatformTest "practice/$id/grades" $null GET 40300
$null=Invoke-PlatformTest "knowledge?courseId=$other" $null GET 40300
if((Invoke-PlatformTest "assignments/$aid").knowledge[0].points.Count -ne 1){throw 'assignment'}
if((Invoke-PlatformTest practice).problems[0].chapters[0].points.Count -ne 2){throw 'practice'}
foreach($s in @('int main(){return 0;}',"#include <iostream>`nint main(){long long x,y; std::cin>>x>>y; std::cout<<x+y;}")){$null=Invoke-PlatformTest "practice/$id" @{source=$s}}
for($i=0;$i -lt 40;$i++){Start-Sleep 1;$rows=Invoke-PlatformTest "practice/$id";if($rows[0].verdict){break}}
$rows|Select-Object verdict,message
$h=$teacher
$grades=Invoke-PlatformTest "practice/$id/grades"
$grades|Select-Object number,attempts,latest
if($grades.Count -ne 2 -or $rows[0].verdict -ne 'AC' -or $rows[1].verdict -ne 'WA'){throw 'judge mismatch'}
Write-Host 'PASS: course, knowledge, assignment, question, publication, access, judge, grades'
