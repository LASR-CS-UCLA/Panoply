LINES=`wc -l $1 | cut -d' ' -f 1`
for((i=$3; i<=$LINES; i++))
  do
    LINE=`head -n ${i} $1 | tail -n 1`
    echo $LINE
    i=$((${i} + $2))
  done
