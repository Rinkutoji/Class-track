#!/usr/bin/env bash
# Runs the migrations on a throwaway database and checks that bad data is rejected.
# Usage: ./db-tests/check-constraints.sh -uroot -p     (arguments go to the mysql client)
set -u
cd "$(dirname "$0")/.."
DB=classtrack_constraint_check
MYSQL=(mysql "$@")
pass=0; fail=0

"${MYSQL[@]}" -e "DROP DATABASE IF EXISTS $DB; CREATE DATABASE $DB CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci" || exit 1
for f in src/main/resources/db/migration/V*.sql; do
    "${MYSQL[@]}" "$DB" < "$f" || { echo "Migration failed: $f"; exit 1; }
done

run() { "${MYSQL[@]}" "$DB" -e "$1" >/dev/null 2>&1; }
accept() { if run "$2"; then pass=$((pass+1)); echo "PASS  $1"; else fail=$((fail+1)); echo "FAIL  $1"; fi; }
# A rejection only counts when the expected constraint is the one that fired.
reject() {
    local out
    if out=$("${MYSQL[@]}" "$DB" -e "$3" 2>&1); then fail=$((fail+1)); echo "FAIL  $1 (accepted)"
    elif [[ "$out" == *"$2"* ]]; then pass=$((pass+1)); echo "PASS  $1"
    else fail=$((fail+1)); echo "FAIL  $1: $out"; fi
}

T="UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)"
run "INSERT INTO users VALUES
  (1,'teacher1','x','Teacher One',NULL,NULL,'TEACHER','ACTIVE',0,$T),
  (2,'teacher2','x','Teacher Two',NULL,NULL,'TEACHER','ACTIVE',0,$T),
  (3,'student1','x','សិស្ស ទីមួយ',NULL,NULL,'STUDENT','ACTIVE',0,$T)"
run "INSERT INTO teachers VALUES (1,1,'T001',NULL,$T), (2,2,'T002',NULL,$T)"
run "INSERT INTO students VALUES (1,3,'S001','FEMALE',NULL,NULL,NULL,NULL,$T)"

accept "first active academic year" "INSERT INTO academic_years (id,name,start_date,end_date,status,created_at,updated_at) VALUES (1,'2026-2027','2026-11-01','2027-08-31','ACTIVE',$T)"
reject "second active academic year" uq_academic_years_active "INSERT INTO academic_years (name,start_date,end_date,status,created_at,updated_at) VALUES ('X','2027-11-01','2028-08-31','ACTIVE',$T)"
reject "year ending before it starts" ck_academic_years_dates "INSERT INTO academic_years (name,start_date,end_date,status,created_at,updated_at) VALUES ('Y','2028-01-01','2027-01-01','PLANNED',$T)"
accept "second planned year" "INSERT INTO academic_years (id,name,start_date,end_date,status,created_at,updated_at) VALUES (2,'2027-2028','2027-11-01','2028-08-31','PLANNED',$T)"
run "INSERT INTO classes (id,academic_year_id,name,created_at,updated_at) VALUES (1,1,'10A',$T), (2,1,'10B',$T)"

E="INSERT INTO class_enrollments (student_id,class_id,academic_year_id,enrolled_on,status,created_at,updated_at) VALUES"
accept "enroll student" "$E (1,1,1,'2026-11-02','ACTIVE',$T)"
reject "second active class in the same year" uq_enrollments_active "$E (1,2,1,'2026-11-02','ACTIVE',$T)"
reject "enrollment year that differs from class year" fk_enrollments_class "$E (1,2,2,'2026-11-02','ACTIVE',$T)"
accept "historical enrollment is kept" "$E (1,2,1,'2026-11-01','TRANSFERRED',$T)"

H="INSERT INTO class_teachers (class_id,teacher_id,role,created_at,updated_at) VALUES"
accept "assign homeroom teacher" "$H (1,1,'HOMEROOM',$T)"
reject "second homeroom teacher" uq_class_teachers_homeroom "$H (1,2,'HOMEROOM',$T)"

S="INSERT INTO subjects (code,name,created_by,created_at,updated_at) VALUES"
accept "create subject" "$S ('MATH','Mathematics',1,$T)"
reject "duplicate subject code in lower case" uq_subjects_code "$S ('math','Again',1,$T)"

run "INSERT INTO class_subjects (id,class_id,subject_id,created_at,updated_at) SELECT 1,1,id,$T FROM subjects WHERE code='MATH'"
run "INSERT INTO grading_periods (id,academic_year_id,period_type,code,name,start_date,end_date,created_at,updated_at) VALUES (1,1,'MONTH','2026-11','November','2026-11-01','2026-11-30',$T)"
run "INSERT INTO assessments (id,class_subject_id,grading_period_id,assessment_type,title,max_score,assessment_date,created_by,created_at,updated_at) VALUES (1,1,1,'QUIZ','Quiz 1',20,'2026-11-10',1,$T)"

C="INSERT INTO scores (assessment_id,enrollment_id,score,status,entered_by,created_at,updated_at) VALUES"
reject "negative score" ck_scores_value "$C (1,1,-1,'SCORED',1,$T)"
reject "SCORED without a value" ck_scores_status "$C (1,1,NULL,'SCORED',1,$T)"
accept "valid score" "$C (1,1,15,'SCORED',1,$T)"
reject "duplicate score entry" uq_scores_entry "$C (1,1,16,'SCORED',1,$T)"

G="INSERT INTO grading_rules (academic_year_id,period_type,pass_threshold,created_at,updated_at) VALUES"
accept "year default rule" "$G (1,'MONTH',50,$T)"
reject "second default rule with same version" uq_grading_rules_scope "$G (1,'MONTH',60,$T)"

A="INSERT INTO attendance_records (student_id,class_id,attendance_date,status,recorded_by,created_at,updated_at) VALUES"
accept "record attendance" "$A (1,1,'2026-11-10','PRESENT',1,$T)"
reject "duplicate attendance for one day" uq_attendance_day "$A (1,1,'2026-11-10','ABSENT',1,$T)"
reject "late report without arrival time" ck_requests_late "INSERT INTO attendance_requests (student_id,class_id,request_type,start_date,end_date,reason,created_at,updated_at) VALUES (1,1,'LATE','2026-11-10','2026-11-10','traffic',$T)"
reject "deleting a subject that is in use" fk_class_subjects_subject "DELETE FROM subjects WHERE code='MATH'"

"${MYSQL[@]}" -e "DROP DATABASE $DB"
echo "---"; echo "$pass passed, $fail failed"
[ "$fail" -eq 0 ]
